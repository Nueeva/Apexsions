package com.apexsions.fishing.gui;

import com.apexsions.core.api.ApexsionsCoreProvider;
import com.apexsions.fishing.ApexsionsFishing;
import com.apexsions.fishing.gui.profile.FishingProfileGUI;
import com.apexsions.fishing.model.FishingLootItem;
import com.apexsions.fishing.model.PlayerFishingStats;
import com.apexsions.fishing.service.PrimeFishDeliveryService;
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Painted 36-slot Prime Fish (1.5x) & Delivery Contracts GUI (/fish delivery, U+E452).
 */
public class FishingDeliveryGUI implements InventoryHolder {

    private static final int SLOT_CLOCK = 4;
    private static final int[] PRIME_SLOTS = {11, 15};
    private static final int SLOT_PRIME_BADGE = 13;
    private static final int[] CONTRACT_SLOTS = {20, 22, 24};
    private static final int SLOT_BACK = 31;

    private final ApexsionsFishing plugin;
    private final Player player;
    private final boolean viewerHasPack;
    private final Inventory inventory;
    private final MiniMessage mm = MiniMessage.miniMessage();
    private final Map<Integer, Integer> slotToContractIndex = new HashMap<>();

    public FishingDeliveryGUI(@NotNull ApexsionsFishing plugin, @NotNull Player player) {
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
        String fallback = "<gold><bold>Primadona 1.5x & Kontrak</bold></gold>";
        if (viewerHasPack) {
            try {
                var api = ApexsionsCoreProvider.get();
                if (api != null) return api.buildPaintedMenuTitle("fish_delivery", fallback, player.getUniqueId());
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
        slotToContractIndex.clear();

        ItemStack bg = createFiller(Material.CYAN_STAINED_GLASS_PANE);
        ItemStack corner = createFiller(Material.BLACK_STAINED_GLASS_PANE);
        for (int i = 0; i < 36; i++) {
            inventory.setItem(i, (i == 0 || i == 8 || i == 27 || i == 35) ? corner : bg);
        }

        PrimeFishDeliveryService svc = plugin.getPrimeFishDeliveryService();
        long remainSec = svc != null ? svc.getSecondsUntilNextRotation(System.currentTimeMillis()) : 0L;
        long hrs = remainSec / 3600L;
        long mins = (remainSec % 3600L) / 60L;

        inventory.setItem(SLOT_CLOCK, createItem(Material.CLOCK,
                "<#f5c542><bold>Rotasi 6 Jam</bold></#f5c542>",
                List.of(
                        "<gray>Sisa waktu rotasi:</gray> <yellow>" + String.format("%02dj %02dm", hrs, mins) + "</yellow>",
                        "<gray>Ikan Primadona terjual <gold><bold>1.5x</bold></gold> otomatis",
                        "<gray>di <white>/fish sell</white> & Auto-Sell!</gray>"
                ), 0));

        inventory.setItem(SLOT_PRIME_BADGE, createItem(Material.GOLD_INGOT,
                "<gold><bold>★ Bonus Primadona x1.5 ★</bold></gold>",
                List.of("<gray>Jual 2 spesies di kiri/kanan selama rotasi ini.</gray>"), 0));

        if (svc != null) {
            List<String> primes = svc.getPrimeFishIds();
            for (int i = 0; i < Math.min(primes.size(), PRIME_SLOTS.length); i++) {
                FishingLootItem info = plugin.getLootGenerator().getFishById(primes.get(i));
                if (info == null) continue;
                inventory.setItem(PRIME_SLOTS[i], createItem(
                        info.getMaterial(),
                        "<gold>★ </gold>" + info.getDisplayName(),
                        List.of(
                                "<gray>Perairan:</gray> <" + info.getEnvironment().getAccentHex() + ">" + info.getEnvironment().getDisplayName() + "</" + info.getEnvironment().getAccentHex() + ">",
                                "<gray>Harga Jual:</gray> <gold><bold>1.5x Lipat!</bold></gold>",
                                "<dark_gray>Otomatis berlaku di /fish sell.</dark_gray>"
                        ),
                        info.getCustomModelData()
                ));
            }

            PlayerFishingStats stats = plugin.getVaultStorage().getStats(player.getUniqueId());
            List<PrimeFishDeliveryService.DeliveryContract> contracts = svc.getActiveContracts();
            for (int i = 0; i < Math.min(contracts.size(), CONTRACT_SLOTS.length); i++) {
                var c = contracts.get(i);
                int slot = CONTRACT_SLOTS[i];
                slotToContractIndex.put(slot, c.index());
                boolean done = stats.hasClaimedDelivery(c.claimKey());

                int have = 0;
                for (int invSlot = 0; invSlot < 36; invSlot++) {
                    ItemStack st = player.getInventory().getItem(invSlot);
                    if (st != null && c.fishId().equalsIgnoreCase(plugin.getLootGenerator().getFishId(st))) {
                        have += st.getAmount();
                    }
                }
                List<String> lore = List.of(
                        "<gray>Perairan:</gray> <" + c.environment().getAccentHex() + ">" + c.environment().getDisplayName() + "</" + c.environment().getAccentHex() + ">",
                        "<gray>Target:</gray> <white>" + c.requiredCount() + "x</white> " + c.displayName(),
                        "<gray>Di Tas:</gray> " + (have >= c.requiredCount() ? "<green>" : "<yellow>") + have + " / " + c.requiredCount() + (have >= c.requiredCount() ? "</green>" : "</yellow>"),
                        "",
                        "<gray>Hadiah:</gray> <gold>Rp " + String.format("%,d", c.rupiahReward()) + "</gold>",
                        "  <light_purple>+" + c.entropyReward() + " Entropy</light_purple> <dark_gray>·</dark_gray> <yellow>+" + c.baitReward() + " Umpan</yellow>",
                        "",
                        done ? "<green><bold>✓ SUDAH DIKLAIM</bold></green>"
                                : (have >= c.requiredCount() ? "<green>▸ Klik untuk setor & klaim!</green>" : "<gray>Kumpulkan ikan di tasmu dulu.</gray>")
                );
                inventory.setItem(slot, createItem(
                        done ? Material.LIME_DYE : c.icon(),
                        (done ? "<green>[SELESAI] </green>" : "<#38bdf8><bold>Kontrak #" + (i + 1) + "</bold></#38bdf8> ") + c.displayName(),
                        lore,
                        done ? 0 : c.customModelData()
                ));
            }
        }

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
        Integer idx = slotToContractIndex.get(slot);
        if (idx != null && plugin.getPrimeFishDeliveryService() != null) {
            if (plugin.getPrimeFishDeliveryService().completeContract(player, idx)) {
                render();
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
