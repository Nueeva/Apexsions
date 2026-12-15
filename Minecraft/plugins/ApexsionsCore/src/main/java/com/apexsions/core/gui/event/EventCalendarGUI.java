package com.apexsions.core.gui.event;

import com.apexsions.core.ApexsionsCorePlugin;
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

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * 45-Slot Bedrock-safe Cross-Plugin Event Calendar GUI (/events, /event, /jadwal).
 * Shows live server events across Core, Fishing, BattlePass, Caravan, Vote Party,
 * Daily Streak, Kingdom War, and World Bosses with single-tap shortcuts.
 */
public class EventCalendarGUI implements InventoryHolder {

    private static final ZoneId WIB = ZoneId.of("Asia/Jakarta");
    private static final DateTimeFormatter WIB_FMT = DateTimeFormatter.ofPattern("HH:mm 'WIB' · dd MMM yyyy");

    private final ApexsionsCorePlugin plugin;
    private final Player player;
    private final Inventory inventory;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public EventCalendarGUI(ApexsionsCorePlugin plugin, Player player) {
        this.plugin = plugin;
        this.player = player;
        this.inventory = Bukkit.createInventory(this, 45, mm.deserialize("<#f5c542><bold>Kalender Event Apexsions</bold></#f5c542>"));
        buildGUI();
    }

    public void open() {
        buildGUI();
        player.openInventory(inventory);
    }

    public void buildGUI() {
        inventory.clear();

        ItemStack border = createGlass(Material.BLACK_STAINED_GLASS_PANE, "<dark_gray> </dark_gray>");
        ItemStack accent = createGlass(Material.YELLOW_STAINED_GLASS_PANE, "<dark_gray> </dark_gray>");
        ItemStack fill = createGlass(Material.GRAY_STAINED_GLASS_PANE, "<dark_gray> </dark_gray>");

        for (int i = 0; i < 45; i++) {
            if (i < 9 || i >= 36 || i % 9 == 0 || i % 9 == 8) {
                inventory.setItem(i, border);
            } else {
                inventory.setItem(i, fill);
            }
        }
        inventory.setItem(1, accent);
        inventory.setItem(7, accent);
        inventory.setItem(37, accent);
        inventory.setItem(43, accent);

        String nowWib = ZonedDateTime.now(WIB).format(WIB_FMT);

        // Header Slot 4
        inventory.setItem(4, createItem(Material.CLOCK, "<#f5c542><bold>Jadwal & Status Event Live</bold></#f5c542>", List.of(
                "<gray>Waktu Server:</gray> <white>" + nowWib + "</white>",
                "",
                "<gray>Pantau seluruh event aktif lintas plugin di satu menu.</gray>",
                "<gray>Klik/tap salah satu kartu untuk langsung menuju fiturnya.</gray>"
        ), false));

        // Slot 19: Vote Party
        int vpCount = plugin.getVotePartyManager() != null ? plugin.getVotePartyManager().getCurrentVotes() : 0;
        int vpTarget = plugin.getVotePartyManager() != null ? plugin.getVotePartyManager().getThreshold() : 25;
        inventory.setItem(19, createItem(Material.FIREWORK_ROCKET, "<gold><bold>Vote Party</bold></gold>", List.of(
                "<gray>Progres:</gray> <#f5c542><bold>" + vpCount + " / " + vpTarget + "</bold></#f5c542> <gray>Vote</gray>",
                "<gray>Hadiah:</gray> <white>Vote Crate Key & Saldo untuk seluruh pemain online!</white>",
                "",
                "<#f5c542>Klik untuk membuka /vote</#f5c542>"
        ), vpCount >= Math.max(1, vpTarget - 5)));

        // Slot 20: Daily Login Streak (7-Day WIB)
        boolean canClaimDaily = plugin.getDailyRewardManager() != null
                && plugin.getDailyRewardManager().canClaimToday(player.getUniqueId());
        inventory.setItem(20, createItem(Material.SUNFLOWER, "<yellow><bold>Daily Login Streak</bold></yellow>", List.of(
                "<gray>Status Hari Ini:</gray> " + (canClaimDaily ? "<green><bold>Siap Diklaim!</bold></green>" : "<gray>Sudah Diklaim</gray>"),
                "<gray>Reset Harian:</gray> <white>Setiap 00:00 WIB (7 Hari Bertingkat)</white>",
                "",
                "<#f5c542>Klik untuk membuka /daily</#f5c542>"
        ), canClaimDaily));

        // Slot 21: Caravan Black Market
        boolean caravanActive = plugin.getCaravanManager() != null && plugin.getCaravanManager().isActive();
        inventory.setItem(21, createItem(Material.CHEST_MINECART, "<light_purple><bold>Caravan Black Market</bold></light_purple>", List.of(
                "<gray>Status:</gray> " + (caravanActive ? "<green><bold>SEDANG BERLANGSUNG!</bold></green>" : "<yellow>Menunggu Kedatangan</yellow>"),
                "<gray>Isi:</gray> <white>Item langka & penawaran terbatas pasar keliling.</white>",
                "",
                "<#f5c542>Klik untuk membuka /caravan</#f5c542>"
        ), caravanActive));

        // Slot 22: Kingdom War
        boolean warActive = plugin.getWarManager() != null && plugin.getWarManager().isWarActive();
        inventory.setItem(22, createItem(Material.NETHERITE_SWORD, "<red><bold>Kingdom War</bold></red>", List.of(
                "<gray>Status:</gray> " + (warActive ? "<red><bold>PERANG AKTIF!</bold></red>" : "<green>Damai</green>"),
                "<gray>Arena:</gray> <white>Pertempuran antar Zenithar, Solterra & Sylvamoor.</white>",
                "",
                "<#f5c542>Klik untuk membuka /kingdom</#f5c542>"
        ), warActive));

        // Slot 23: Fishing Derby & Global Surge (soft-hook ApexsionsFishing)
        boolean surgeActive = isFishingSurgeActive();
        boolean derbyActive = isFishingDerbyActive();
        inventory.setItem(23, createItem(Material.FISHING_ROD, "<aqua><bold>Fishing Derby & Surge</bold></aqua>", List.of(
                "<gray>Global Surge:</gray> " + (surgeActive ? "<green><bold>AKTIF (Bonus Rare & Luck!)</bold></green>" : "<gray>Standar</gray>"),
                "<gray>Fishing Derby:</gray> " + (derbyActive ? "<gold><bold>SEDANG BERLANGSUNG!</bold></gold>" : "<yellow>Terjadwal Berkala</yellow>"),
                "<gray>Tips:</gray> <white>Mengalahkan Abyssal Leviathan memicu Surge 5 menit!</white>",
                "",
                "<#f5c542>Klik untuk membuka /fish</#f5c542>"
        ), surgeActive || derbyActive));

        // Slot 24: World Bosses (MythicMobs)
        inventory.setItem(24, createItem(Material.WITHER_SKELETON_SKULL, "<dark_red><bold>4 World Bosses</bold></dark_red>", List.of(
                "<gray>Boss Kerajaan & Samudra:</gray>",
                "<dark_gray>·</dark_gray> <#f5c542>Zenithar Storm Golem</#f5c542> <gray>(Lv. 65)</gray>",
                "<dark_gray>·</dark_gray> <#ef5350>Solterra Solar Warden</#ef5350> <gray>(Lv. 75)</gray>",
                "<dark_gray>·</dark_gray> <#2ecc71>Sylvamoor Elder Warden</#2ecc71> <gray>(Lv. 70)</gray>",
                "<dark_gray>·</dark_gray> <aqua>Abyssal Leviathan</aqua> <gray>(Lv. 90 · Surge 5m)</gray>",
                "",
                "<gray>Pengumuman spawn muncul di chat & Discord resmi.</gray>"
        ), false));

        // Slot 25: BattlePass Quests & Season
        inventory.setItem(25, createItem(Material.EXPERIENCE_BOTTLE, "<green><bold>BattlePass & Quest</bold></green>", List.of(
                "<gray>Quest Harian & Mingguan:</gray> <white>Aktif sepanjang season</white>",
                "<gray>Fitur:</gray> <white>Klaim hadiah Citizen, Sio & Exsio Pass in-game.</white>",
                "",
                "<#f5c542>Klik untuk membuka /bp</#f5c542>"
        ), false));

        // Slot 40: Close
        inventory.setItem(40, createItem(Material.BARRIER, "<red><bold>Tutup Menu</bold></red>",
                List.of("<gray>Klik untuk menutup kalender event.</gray>"), false));
    }

    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        if (event.getClickedInventory() == null || !event.getClickedInventory().equals(inventory)) {
            return;
        }
        int slot = event.getRawSlot();
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);

        switch (slot) {
            case 19 -> { player.closeInventory(); player.performCommand("vote"); }
            case 20 -> { player.closeInventory(); player.performCommand("daily"); }
            case 21 -> { player.closeInventory(); player.performCommand("caravan"); }
            case 22 -> { player.closeInventory(); player.performCommand("kingdom"); }
            case 23 -> { player.closeInventory(); player.performCommand("fish"); }
            case 25 -> { player.closeInventory(); player.performCommand("bp"); }
            case 40 -> player.closeInventory();
            default -> {}
        }
    }

    private boolean isFishingSurgeActive() {
        try {
            var p = Bukkit.getPluginManager().getPlugin("ApexsionsFishing");
            if (p != null && p.isEnabled()) {
                Object surge = p.getClass().getMethod("getSurgeService").invoke(p);
                if (surge != null) {
                    return (boolean) surge.getClass().getMethod("isSurgeActive").invoke(surge);
                }
            }
        } catch (Throwable ignored) {}
        return false;
    }

    private boolean isFishingDerbyActive() {
        try {
            var p = Bukkit.getPluginManager().getPlugin("ApexsionsFishing");
            if (p != null && p.isEnabled()) {
                Object derby = p.getClass().getMethod("getDerbyService").invoke(p);
                if (derby != null) {
                    return (boolean) derby.getClass().getMethod("isActive").invoke(derby);
                }
            }
        } catch (Throwable ignored) {}
        return false;
    }

    private ItemStack createItem(Material mat, String name, List<String> loreLines, boolean glint) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(mm.deserialize(name));
            List<Component> lore = new ArrayList<>();
            for (String line : loreLines) {
                lore.add(line.isEmpty() ? Component.empty() : mm.deserialize(line));
            }
            meta.lore(lore);
            if (glint) {
                meta.setEnchantmentGlintOverride(true);
            }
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
