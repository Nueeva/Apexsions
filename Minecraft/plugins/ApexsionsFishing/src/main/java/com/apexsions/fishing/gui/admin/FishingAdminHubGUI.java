package com.apexsions.fishing.gui.admin;

import com.apexsions.fishing.ApexsionsFishing;
import com.apexsions.fishing.gui.BaitShopGUI;
import com.apexsions.fishing.gui.VaultShopGUI;
import com.apexsions.fishing.gui.profile.FishingJournalGUI;
import com.apexsions.fishing.integration.WorldEditHook;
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
import java.util.List;

/**
 * Master Admin Hub GUI for ApexsionsFishing (/fish admin).
 * Every card slot is genuinely interactive (no dead slots).
 */
public class FishingAdminHubGUI implements InventoryHolder {

    private final ApexsionsFishing plugin;
    private final Player player;
    private final Inventory inventory;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public static final int SLOT_ROD_CREATOR = 11;
    public static final int SLOT_ROD_CATALOG = 12;
    public static final int SLOT_LOOT_TABLE = 13;
    public static final int SLOT_VAULT_PRICES = 14;
    public static final int SLOT_AFK_SETTINGS = 15;
    public static final int SLOT_BAIT_SHOP = 16;
    public static final int SLOT_FISHING_ZONES = 20;
    public static final int SLOT_SURGE_EVENT = 21;
    public static final int SLOT_RELOAD = 22;
    public static final int SLOT_DERBY_EVENT = 23;
    public static final int SLOT_FISHING_AREA = 24;
    public static final int SLOT_CLOSE = 31;

    public FishingAdminHubGUI(@NotNull ApexsionsFishing plugin, @NotNull Player player) {
        this.plugin = plugin;
        this.player = player;
        this.inventory = Bukkit.createInventory(this, 36, mm.deserialize("<dark_red><bold>Admin Hub Memancing</bold></dark_red>"));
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

        ItemStack borderGlass = createGuiItem(Material.RED_STAINED_GLASS_PANE, " ", List.of());
        for (int i = 0; i < 36; i++) {
            if (i < 9 || i >= 27 || i % 9 == 0 || i % 9 == 8) {
                inventory.setItem(i, borderGlass);
            }
        }

        inventory.setItem(SLOT_ROD_CREATOR, createGuiItem(Material.FISHING_ROD,
                "<#38bdf8><bold>Editor & Pembuat Pancingan</bold></#38bdf8>",
                List.of(
                        "<gray>Rakit pancingan kustom dan simpan ke rods.yml.</gray>",
                        "",
                        "<yellow>Klik untuk membuka Rod Creator</yellow>"
                ), 1002));

        inventory.setItem(SLOT_ROD_CATALOG, createGuiItem(Material.CHEST,
                "<gold><bold>Ambil Pancingan Katalog</bold></gold>",
                List.of(
                        "<gray>Pancingan terdaftar: <yellow>" + plugin.getRodManager().getAllRods().size() + " jenis</yellow></gray>",
                        "",
                        "<yellow>Klik untuk mengambil seluruh pancingan katalog</yellow>"
                )));

        inventory.setItem(SLOT_LOOT_TABLE, createGuiItem(Material.TROPICAL_FISH,
                "<aqua><bold>Katalog Spesies Ikan</bold></aqua>",
                List.of(
                        "<gray>Total spesies: <yellow>" + plugin.getLootGenerator().getAllFishSpecies().size() + "</yellow></gray>",
                        "<gray>Konfigurasi: <white>loot.yml</white></gray>",
                        "",
                        "<yellow>Klik untuk membuka Jurnal Spesies</yellow>"
                ), 3005));

        int maxPages = plugin.getMaxVaultPages();
        int rupiahLimit = plugin.getRupiahPageLimit();
        inventory.setItem(SLOT_VAULT_PRICES, createGuiItem(Material.EMERALD,
                "<green><bold>Pratinjau Toko Brankas</bold></green>",
                List.of(
                        "<gray>Maksimal kapasitas: <aqua>" + maxPages + " halaman</aqua></gray>",
                        "<gray>Hal. 2-" + rupiahLimit + ": <yellow>Rupiah / Diamond</yellow></gray>",
                        "<gray>Hal. " + (rupiahLimit + 1) + "-" + maxPages + ": <aqua>Diamond Only</aqua></gray>",
                        "",
                        "<yellow>Klik untuk membuka Toko Brankas</yellow>"
                )));

        boolean afkEnabled = plugin.getConfig().getBoolean("settings.afk-fishing.enabled", true);
        int defaultDelay = plugin.getDefaultCatchDelaySeconds();
        boolean autoVault = plugin.getConfig().getBoolean("settings.afk-fishing.auto-deposit-to-vault-if-full", true);
        inventory.setItem(SLOT_AFK_SETTINGS, createGuiItem(Material.CLOCK,
                "<light_purple><bold>Status AFK Fishing Global</bold></light_purple>",
                List.of(
                        "<gray>Status AFK: " + (afkEnabled ? "<green><bold>Aktif</bold></green>" : "<red><bold>Nonaktif</bold></red>") + "</gray>",
                        "<gray>Jeda bawaan: <aqua>" + defaultDelay + " detik</aqua></gray>",
                        "<gray>Auto-deposit brankas: " + (autoVault ? "<green>Aktif</green>" : "<red>Nonaktif</red>") + "</gray>",
                        "",
                        "<yellow>Klik untuk menyalakan / mematikan AFK Fishing</yellow>"
                )));

        inventory.setItem(SLOT_BAIT_SHOP, createGuiItem(Material.GLOW_BERRIES,
                "<#38bdf8><bold>Toko Kuota Umpan Virtual</bold></#38bdf8>",
                List.of(
                        "<gray>Paket tersedia: <yellow>" + plugin.getShopConfigManager().getBaitPackages().size() + " paket</yellow></gray>",
                        "",
                        "<yellow>Klik untuk membuka Toko Umpan</yellow>"
                ), 2002));

        int totalZones = plugin.getZoneManager().getAllZones().size();
        boolean weReady = WorldEditHook.isAvailable();
        inventory.setItem(SLOT_FISHING_ZONES, createGuiItem(Material.MAP,
                "<#38bdf8><bold>Manajemen Zona Memancing</bold></#38bdf8>",
                List.of(
                        "<gray>Total zona aktif: <yellow>" + totalZones + " area</yellow></gray>",
                        "<gray>WorldEdit: " + (weReady ? "<green>Terhubung</green>" : "<red>Tidak terpasang</red>") + "</gray>",
                        "",
                        "<yellow>Klik untuk membuka Pengelola Zona</yellow>"
                )));

        boolean surgeActive = plugin.getSurgeService() != null && plugin.getSurgeService().isActive();
        inventory.setItem(SLOT_SURGE_EVENT, createGuiItem(
                surgeActive ? Material.BEACON : Material.HEART_OF_THE_SEA,
                "<aqua><bold>Global Fishing Surge</bold></aqua>",
                List.of(
                        "<gray>Status:</gray> " + (surgeActive ? "<green><bold>AKTIF</bold></green>" : "<red>Nonaktif</red>"),
                        "<gray>Efek: <green>2x Luck</green>, <gold>1.5x Bobot</gold>, <light_purple>1.5x Buku</light_purple></gray>",
                        "",
                        surgeActive
                                ? "<yellow>Klik untuk menghentikan Surge</yellow>"
                                : "<yellow>Klik untuk mulai Surge 15 menit</yellow>"
                )));

        inventory.setItem(SLOT_RELOAD, createGuiItem(Material.NETHER_STAR,
                "<gold><bold>Muat Ulang Semua Konfigurasi</bold></gold>",
                List.of(
                        "<gray>Muat ulang config, loot, rods, baits,</gray>",
                        "<gray>vault-prices, zones, dan cache leaderboard.</gray>",
                        "",
                        "<yellow>Klik untuk reload sekarang</yellow>"
                )));

        boolean derbyActive = plugin.getDerbyService() != null && plugin.getDerbyService().isActive();
        inventory.setItem(SLOT_DERBY_EVENT, createGuiItem(
                derbyActive ? Material.GOLDEN_HELMET : Material.BELL,
                "<gold><bold>Turnamen Fishing Derby</bold></gold>",
                List.of(
                        "<gray>Status:</gray> " + (derbyActive ? "<green><bold>SEDANG BERJALAN</bold></green>" : "<red>Nonaktif</red>"),
                        "<gray>Lomba tangkapan Top-3 berhadiah Rupiah & Umpan.</gray>",
                        "",
                        derbyActive
                                ? "<yellow>Klik untuk akhiri & bagikan hadiah</yellow>"
                                : "<yellow>Klik untuk mulai Derby 10 menit</yellow>"
                )));

        var areaLoc = plugin.getFishingAreaLocation();
        String areaText = (areaLoc != null && areaLoc.getWorld() != null)
                ? areaLoc.getWorld().getName() + " (" + areaLoc.getBlockX() + ", " + areaLoc.getBlockY() + ", " + areaLoc.getBlockZ() + ")"
                : "Belum diatur";
        boolean areaBoost = plugin.getConfig().getBoolean("fishing-area.boost.enabled", true);
        int areaRadius = plugin.getConfig().getInt("fishing-area.boost.radius", 45);
        inventory.setItem(SLOT_FISHING_AREA, createGuiItem(Material.COMPASS,
                "<#38bdf8><bold>Lokasi Warp /fishingarea</bold></#38bdf8>",
                List.of(
                        "<gray>Lokasi saat ini: <white>" + areaText + "</white></gray>",
                        "<gray>Boost Radius: " + (areaBoost ? "<green>Aktif (" + areaRadius + " blok)</green>" : "<red>Nonaktif</red>") + "</gray>",
                        "<gray>Atur boost: <white>/fishingarea boost</white></gray>",
                        "",
                        "<yellow>Klik Kiri:</yellow> <white>Set di posisi Anda berdiri sekarang</white>",
                        "<aqua>Klik Kanan:</aqua> <white>Teleport ke lokasi Fishing Area</white>"
                )));

        inventory.setItem(SLOT_CLOSE, createGuiItem(Material.BARRIER,
                "<red><bold>Tutup Menu</bold></red>",
                List.of("<gray>Klik untuk keluar.</gray>")));
    }

    public void handleClick(@NotNull InventoryClickEvent event) {
        event.setCancelled(true);
        int slot = event.getRawSlot();

        switch (slot) {
            case SLOT_ROD_CREATOR -> {
                new AdminRodCreatorGUI(plugin, player).open();
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
            }
            case SLOT_ROD_CATALOG -> {
                for (var rod : plugin.getRodManager().getAllRods()) {
                    player.getInventory().addItem(plugin.getRodManager().createRod(rod));
                }
                player.playSound(player.getLocation(), Sound.ENTITY_ITEM_PICKUP, 1.0f, 1.2f);
                player.sendMessage(plugin.prefixedMessage("<green>Seluruh pancingan katalog diberikan ke inventori Anda.</green>"));
            }
            case SLOT_LOOT_TABLE -> {
                new FishingJournalGUI(plugin, player).open();
                player.playSound(player.getLocation(), Sound.ITEM_BOOK_PAGE_TURN, 1.0f, 1.0f);
            }
            case SLOT_VAULT_PRICES -> {
                new VaultShopGUI(plugin, player).open();
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
            }
            case SLOT_AFK_SETTINGS -> {
                boolean next = !plugin.getConfig().getBoolean("settings.afk-fishing.enabled", true);
                plugin.getConfig().set("settings.afk-fishing.enabled", next);
                plugin.saveConfig();
                if (!next) {
                    plugin.getAfkFishingService().cancelAllTasks();
                }
                player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1.0f, next ? 1.4f : 0.8f);
                player.sendMessage(plugin.prefixedMessage("<yellow>AFK Fishing global sekarang: " + (next ? "<green>Aktif</green>" : "<red>Nonaktif</red>") + ".</yellow>"));
                render();
            }
            case SLOT_BAIT_SHOP -> {
                new BaitShopGUI(plugin, player).open();
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
            }
            case SLOT_FISHING_ZONES -> {
                new FishingZoneListGUI(plugin, player).open();
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
            }
            case SLOT_SURGE_EVENT -> {
                if (plugin.getSurgeService() != null) {
                    if (plugin.getSurgeService().isActive()) {
                        plugin.getSurgeService().stopSurge(true);
                    } else {
                        plugin.getSurgeService().startSurge(15, player.getName());
                    }
                    player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1.0f, 1.3f);
                    render();
                }
            }
            case SLOT_DERBY_EVENT -> {
                if (plugin.getDerbyService() != null) {
                    if (plugin.getDerbyService().isActive()) {
                        plugin.getDerbyService().stopDerby(true);
                    } else {
                        plugin.getDerbyService().startDerby(10);
                    }
                    player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1.0f, 1.2f);
                    render();
                }
            }
            case SLOT_RELOAD -> {
                plugin.reloadConfig();
                plugin.getShopConfigManager().reload();
                plugin.getLootGenerator().reload();
                plugin.getRodManager().reload();
                plugin.getZoneManager().reload();
                plugin.getVaultStorageManager().refreshLeaderboardAsync();
                player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_CHIME, 1.0f, 1.4f);
                player.sendMessage(plugin.prefixedMessage("<green>Seluruh konfigurasi ApexsionsFishing berhasil dimuat ulang.</green>"));
                render();
            }
            case SLOT_FISHING_AREA -> {
                if (event.getClick().isRightClick()) {
                    player.closeInventory();
                    plugin.teleportToFishingArea(player);
                } else {
                    plugin.setFishingAreaLocation(player.getLocation());
                    player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.9f, 1.3f);
                    player.sendMessage(plugin.prefixedMessage("<green>Lokasi <yellow>/fishingarea</yellow> berhasil diatur ke posisi Anda berdiri.</green>"));
                    render();
                }
            }
            case SLOT_CLOSE -> {
                player.closeInventory();
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
            }
            default -> {}
        }
    }

    private ItemStack createGuiItem(Material mat, String name, List<String> lore) {
        return createGuiItem(mat, name, lore, 0);
    }

    private ItemStack createGuiItem(Material mat, String name, List<String> lore, int customModelData) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(mm.deserialize(name));
            if (customModelData > 0) {
                meta.setCustomModelData(customModelData);
            }
            List<Component> compLore = new ArrayList<>();
            for (String l : lore) {
                compLore.add(mm.deserialize(l));
            }
            meta.lore(compLore);
            item.setItemMeta(meta);
        }
        return item;
    }
}
