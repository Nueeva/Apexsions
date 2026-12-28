package com.apexsions.core.daily;

import com.apexsions.core.ApexsionsCorePlugin;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Interactive 27-slot GUI for Apexsions 7-day Daily Login Streak (/daily).
 */
public class DailyRewardGUI implements InventoryHolder {

    private static final int SLOT_INFO = 4;
    private static final int[] DAY_SLOTS = {10, 11, 12, 13, 14, 15, 16};
    private static final int SLOT_CLAIM_BTN = 22;

    private final ApexsionsCorePlugin plugin;
    private final DailyRewardManager manager;
    private final Player player;
    private final boolean viewerHasPack;
    private final Inventory inventory;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public DailyRewardGUI(ApexsionsCorePlugin plugin, DailyRewardManager manager, Player player) {
        this.plugin = plugin;
        this.manager = manager;
        this.player = player;
        this.viewerHasPack = plugin.getApi() != null && plugin.getApi().hasCustomResourcePack(player.getUniqueId());
        Component title = com.apexsions.core.ui.UiHudGlyphs.buildPaintedMenuTitle(
                "daily",
                "<#f5c542><bold>Hadiah Harian (7-Hari Streak)</bold></#f5c542>",
                viewerHasPack
        );
        this.inventory = Bukkit.createInventory(this, 27, title);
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

        ItemStack border = com.apexsions.core.ui.UiHudGlyphs.createMenuFiller(viewerHasPack, Material.GRAY_STAINED_GLASS_PANE);
        for (int i = 0; i < 27; i++) {
            inventory.setItem(i, border);
        }

        boolean canClaim = manager.canClaimToday(player.getUniqueId());
        int targetDay = manager.resolveTargetDay(player.getUniqueId());
        int completed = manager.getCompletedDaysInCycle(player.getUniqueId());
        DailyRewardManager.StreakRecord rec = manager.getRecord(player.getUniqueId());

        inventory.setItem(SLOT_INFO, makeItem(
                Material.CLOCK,
                "<#f5c542><bold>Streak Login Apexsions</bold></#f5c542>",
                List.of(
                        "<gray>Login setiap hari untuk hadiah bertingkat!</gray>",
                        "",
                        "<gray>Progres Siklus:</gray> <gold>" + completed + " / 7 Hari</gold>",
                        "<gray>Total Klaim:</gray> <white>" + rec.getTotalClaims() + "x</white>",
                        "<gray>Reset Harian:</gray> <aqua>00:00 WIB</aqua> <dark_gray>(" + manager.formatTimeUntilNextReset() + ")</dark_gray>"
                )
        ));

        List<DailyRewardManager.DailyRewardTier> tiers = manager.getTiers();
        for (int i = 0; i < tiers.size(); i++) {
            DailyRewardManager.DailyRewardTier tier = tiers.get(i);
            int day = tier.day();
            boolean isClaimedInCycle = day <= completed;
            boolean isReadyToday = canClaim && day == targetDay;

            Material mat;
            String statusLine;
            if (isClaimedInCycle) {
                mat = Material.LIME_DYE;
                statusLine = "<green><bold>✓ SUDAH DIKLAIM</bold></green>";
            } else if (isReadyToday) {
                mat = day == 7 ? Material.NETHER_STAR : Material.CHEST_MINECART;
                statusLine = "<yellow><bold>▶ KLIK UNTUK KLAIM SEKARANG!</bold></yellow>";
            } else {
                mat = day == 7 ? Material.ENDER_CHEST : Material.CHEST;
                statusLine = "<gray>Terkunci (Login berturut-turut)</gray>";
            }

            List<String> lore = new ArrayList<>();
            lore.add("<dark_gray>" + mm.escapeTags(tier.highlightLabel()) + "</dark_gray>");
            lore.add("");
            lore.add("<gray>Hadiah:</gray>");
            if (tier.rupiah() > 0) {
                lore.add("  <green>• Rp " + String.format("%,d", tier.rupiah()) + "</green>");
            }
            if (tier.coreXp() > 0) {
                lore.add("  <aqua>• " + tier.coreXp() + " Core XP</aqua>");
            }
            if (tier.virtualBait() > 0) {
                lore.add("  <yellow>• " + tier.virtualBait() + " Umpan Virtual</yellow>");
            }
            if (tier.crateKeyId() != null && tier.crateKeyAmount() > 0) {
                String safeKey = mm.escapeTags(Character.toUpperCase(tier.crateKeyId().charAt(0)) + tier.crateKeyId().substring(1));
                lore.add("  <light_purple>• " + tier.crateKeyAmount() + "x " + safeKey + " Crate Key</light_purple>");
            }
            if (tier.bonusVoteKeys() > 0) {
                lore.add("  <gold>• " + tier.bonusVoteKeys() + "x Vote Crate Key</gold>");
            }
            lore.add("");
            lore.add(statusLine);

            String titleColor = day == 7 ? "<gradient:#f59e0b:#fde047>" : (isReadyToday ? "<gold>" : (isClaimedInCycle ? "<green>" : "<white>"));
            String titleClose = day == 7 ? "</gradient>" : (isReadyToday ? "</gold>" : (isClaimedInCycle ? "</green>" : "</white>"));
            inventory.setItem(DAY_SLOTS[i], makeItem(mat, titleColor + "<bold>Hari ke-" + day + "</bold>" + titleClose, lore));
        }

        if (canClaim) {
            DailyRewardManager.DailyRewardTier readyTier = manager.getTier(targetDay);
            inventory.setItem(SLOT_CLAIM_BTN, makeItem(
                    Material.EMERALD,
                    "<green><bold>Klaim Hadiah Hari ke-" + targetDay + "</bold></green>",
                    List.of(
                            "<gray>Hadiah:</gray> <white>" + readyTier.describeRewards() + "</white>",
                            "",
                            "<yellow>Klik di sini untuk langsung menerima hadiah!</yellow>"
                    )
            ));
        } else {
            inventory.setItem(SLOT_CLAIM_BTN, makeItem(
                    Material.SUNFLOWER,
                    "<gray><bold>Hadiah Hari Ini Sudah Diklaim</bold></gray>",
                    List.of(
                            "<gray>Kembali lagi besok untuk melanjutkan streak.</gray>",
                            "<gray>Reset dalam:</gray> <aqua>" + manager.formatTimeUntilNextReset() + "</aqua>"
                    )
            ));
        }
    }

    private void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player clicker)) return;
        int slot = event.getRawSlot();
        if (slot < 0 || slot >= 27) return;

        int targetDay = manager.resolveTargetDay(clicker.getUniqueId());
        int targetSlot = DAY_SLOTS[Math.max(0, Math.min(DAY_SLOTS.length - 1, targetDay - 1))];
        if (slot == SLOT_CLAIM_BTN || slot == targetSlot) {
            DailyRewardManager.ClaimResult res = manager.claim(clicker);
            if (!res.success()) {
                clicker.sendMessage(mm.deserialize("<#f5c542>Daily Streak</#f5c542> <dark_gray>·</dark_gray> <yellow>" + res.errorMessage() + "</yellow>"));
                if (clicker.getLocation() != null) {
                    clicker.playSound(clicker.getLocation(), "minecraft:entity.villager.no", 0.9f, 1.0f);
                }
            }
            render();
        }
    }

    private ItemStack makeItem(Material mat, String name, List<String> loreLines) {
        ItemStack stack = new ItemStack(mat);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.displayName(mm.deserialize("<!italic>" + name));
            if (!loreLines.isEmpty()) {
                List<Component> lore = new ArrayList<>();
                for (String line : loreLines) {
                    lore.add(mm.deserialize("<!italic>" + line));
                }
                meta.lore(lore);
            }
            stack.setItemMeta(meta);
        }
        return stack;
    }

    public static class GuiListener implements Listener {
        @EventHandler
        public void onInventoryClick(InventoryClickEvent event) {
            if (event.getInventory().getHolder() instanceof DailyRewardGUI gui) {
                gui.handleClick(event);
            }
        }
    }
}
