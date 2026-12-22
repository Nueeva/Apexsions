package com.apexsions.fishing.gui;

import com.apexsions.core.api.ApexsionsCoreProvider;
import com.apexsions.fishing.ApexsionsFishing;
import com.apexsions.fishing.gui.profile.FishingProfileGUI;
import com.apexsions.fishing.model.PlayerFishingStats;
import com.apexsions.fishing.model.TrapRecord;
import com.apexsions.fishing.service.FishTrapService;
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
 * Painted 36-slot Lazy Zero-Lag Fish Trap Management GUI (/fish trap, U+E454).
 */
public class FishingTrapGUI implements InventoryHolder {

    private static final int SLOT_INFO = 4;
    private static final int[] TRAP_SLOTS = {10, 12, 14, 16};
    private static final int SLOT_HARVEST_ALL = 22;
    private static final int SLOT_SHOP_GEAR = 29;
    private static final int SLOT_BACK = 31;

    private final ApexsionsFishing plugin;
    private final Player player;
    private final boolean viewerHasPack;
    private final Inventory inventory;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public FishingTrapGUI(@NotNull ApexsionsFishing plugin, @NotNull Player player) {
        this.plugin = plugin;
        this.player = player;
        this.viewerHasPack = resolveHasPack(player);
        this.inventory = Bukkit.createInventory(this, 36, resolveTitle());
        render();
    }

    private static boolean resolveHasPack(@NotNull Player player) {
        try {
            var api = ApexsionsCoreProvider.get();
            return api != null && api.hasCustomResourcePack(player.getUniqueId());
        } catch (Throwable ignored) {
            return false;
        }
    }

    private Component resolveTitle() {
        String fallback = "<#f59e0b><bold>Perangkap Ikan (Fish Trap)</bold></#f59e0b>";
        if (viewerHasPack) {
            try {
                var api = ApexsionsCoreProvider.get();
                if (api != null) return api.buildPaintedMenuTitle("fish_trap", fallback, player.getUniqueId());
            } catch (Throwable ignored) {}
        }
        return mm.deserialize(fallback);
    }

    private ItemStack createFiller(@NotNull Material fallbackGlass) {
        if (viewerHasPack) {
            try {
                var api = ApexsionsCoreProvider.get();
                if (api != null) return api.createMenuFiller(player.getUniqueId(), fallbackGlass);
            } catch (Throwable ignored) {}
        }
        return createItem(fallbackGlass, " ", List.of(), 0);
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
        ItemStack bg = createFiller(Material.CYAN_STAINED_GLASS_PANE);
        ItemStack corner = createFiller(Material.BLACK_STAINED_GLASS_PANE);
        for (int i = 0; i < 36; i++) {
            inventory.setItem(i, (i == 0 || i == 8 || i == 27 || i == 35) ? corner : bg);
        }

        FishTrapService svc = plugin.getTrapService();
        PlayerFishingStats stats = plugin.getVaultStorage().getStats(player.getUniqueId());
        int maxAllowed = svc != null ? svc.resolveMaxTraps(player) : 1;
        long intervalMs = svc != null ? svc.getIntervalMs() : FishTrapService.DEFAULT_INTERVAL_MS;
        int maxCap = svc != null ? svc.getMaxCapacity() : FishTrapService.DEFAULT_MAX_CAPACITY;
        List<TrapRecord> traps = stats.getTraps();
        long now = System.currentTimeMillis();

        inventory.setItem(SLOT_INFO, createItem(Material.BARREL,
                "<#f59e0b><bold>Status Perangkap Ikan</bold></#f59e0b>",
                List.of(
                        "<gray>Terpasang:</gray> <yellow>" + traps.size() + " / " + maxAllowed + "</yellow>",
                        "<gray>Interval:</gray> <aqua>" + (intervalMs / 60_000L) + " menit / ikan</aqua>",
                        "<gray>Kapasitas:</gray> <gold>" + maxCap + " ikan / perangkap</gold>",
                        "",
                        "<dark_gray>Kalkulasi otomatis tanpa lag server.</dark_gray>"
                ), FishTrapService.TRAP_CMD));

        for (int i = 0; i < TRAP_SLOTS.length; i++) {
            int slot = TRAP_SLOTS[i];
            if (i >= maxAllowed) {
                inventory.setItem(slot, createItem(Material.IRON_BARS,
                        "<red>Slot #" + (i + 1) + " Terkunci</red>",
                        List.of("<gray>Tingkatkan rank untuk membuka slot ekstra.</gray>"), 0));
            } else if (i >= traps.size()) {
                inventory.setItem(slot, createItem(Material.LIGHT_GRAY_STAINED_GLASS_PANE,
                        "<gray>Slot #" + (i + 1) + " Kosong</gray>",
                        List.of("<gray>Beli Perangkap di <yellow>/fish gear</yellow></gray>", "<gray>lalu klik kanan ke Air atau Lava!</gray>"), 0));
            } else {
                TrapRecord tr = traps.get(i);
                int pending = FishTrapService.computePendingCatches(now - tr.lastCollectEpochMs(), intervalMs, maxCap);
                inventory.setItem(slot, createItem(
                        Material.BARREL,
                        "<gold><bold>Perangkap #" + (i + 1) + "</bold></gold> <gray>(" + tr.environment().getDisplayName() + ")</gray>",
                        List.of(
                                "<gray>Lokasi:</gray> <white>" + tr.worldName() + " (" + tr.x() + ", " + tr.y() + ", " + tr.z() + ")</white>",
                                "<gray>Tangkapan Siap:</gray> " + (pending > 0 ? "<green><bold>" : "<yellow>") + pending + " / " + maxCap + (pending > 0 ? "</bold></green>" : "</yellow>"),
                                "",
                                "<green>▸ Klik Kiri:</green> <white>Panen Ikan</white>",
                                "<red>▸ Klik Kanan:</red> <white>Ambil Kembali Perangkap</white>"
                        ),
                        FishTrapService.TRAP_CMD
                ));
            }
        }

        inventory.setItem(SLOT_HARVEST_ALL, createItem(Material.HOPPER,
                "<green><bold>Panen Semua Perangkap</bold></green>",
                List.of("<gray>Ambil semua ikan siap panen sekaligus.</gray>"), 0));

        inventory.setItem(SLOT_SHOP_GEAR, createItem(Material.COMPASS,
                "<#38bdf8><bold>Beli Perangkap / Gear</bold></#38bdf8>",
                List.of("<gray>Buka toko peralatan di /fish gear.</gray>"), 0));

        inventory.setItem(SLOT_BACK, createItem(Material.ARROW,
                "<yellow><bold>Kembali ke Hub Memancing</bold></yellow>",
                List.of("<gray>Kembali ke /fish</gray>"), 0));
    }

    public void handleClick(@NotNull InventoryClickEvent event) {
        event.setCancelled(true);
        int slot = event.getRawSlot();
        if (slot == SLOT_BACK) {
            new FishingProfileGUI(plugin, player).open();
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
            return;
        }
        if (slot == SLOT_SHOP_GEAR) {
            new FishingGearGUI(plugin, player).open();
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
            return;
        }
        if (slot == SLOT_HARVEST_ALL && plugin.getTrapService() != null) {
            plugin.getTrapService().harvestAllTraps(player);
            render();
            return;
        }
        for (int i = 0; i < TRAP_SLOTS.length; i++) {
            if (slot == TRAP_SLOTS[i] && plugin.getTrapService() != null) {
                var traps = plugin.getVaultStorage().getStats(player.getUniqueId()).getTraps();
                if (i >= traps.size()) return;
                if (event.isRightClick()) {
                    plugin.getTrapService().pickupTrap(player, i);
                } else {
                    plugin.getTrapService().harvestTrap(player, i);
                }
                render();
                return;
            }
        }
    }

    private ItemStack createItem(Material mat, String name, List<String> lore, int cmd) {
        ItemStack stack = new ItemStack(mat);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.displayName(mm.deserialize("<!i>" + name));
            if (cmd > 0) meta.setCustomModelData(cmd);
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS);
            List<Component> out = new ArrayList<>();
            for (String l : lore) out.add(l.isEmpty() ? Component.empty() : mm.deserialize("<!i>" + l));
            meta.lore(out);
            stack.setItemMeta(meta);
        }
        return stack;
    }
}
