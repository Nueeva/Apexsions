package com.apexsions.fishing.gui;

import com.apexsions.fishing.ApexsionsFishing;
import com.apexsions.fishing.gui.profile.FishingProfileGUI;
import com.apexsions.fishing.model.PlayerFishingStats;
import com.apexsions.fishing.service.FishingBountyService;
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
 * Daily Angler Bounties GUI (/fish bounty).
 * Lets players inspect today's 3 fish delivery contracts and claim rewards in 1 tap/click.
 */
public class FishingBountyGUI implements InventoryHolder {

    private static final int SLOT_HEADER = 4;
    private static final int SLOT_BACK = 22;
    private static final int[] ORDER_SLOTS = {11, 13, 15};

    private final ApexsionsFishing plugin;
    private final Player player;
    private final Inventory inventory;
    private final MiniMessage mm = MiniMessage.miniMessage();
    private final Map<Integer, FishingBountyService.DailyBounty> slotToBounty = new HashMap<>();

    public FishingBountyGUI(@NotNull ApexsionsFishing plugin, @NotNull Player player) {
        this.plugin = plugin;
        this.player = player;
        this.inventory = Bukkit.createInventory(this, 27, mm.deserialize("<gold><bold>Pesanan Ikan Harian</bold></gold>"));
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
        slotToBounty.clear();

        ItemStack glass = createGuiItem(Material.CYAN_STAINED_GLASS_PANE, " ", List.of(), 0);
        for (int i = 0; i < 27; i++) {
            if (i < 9 || i >= 18 || i == 9 || i == 17) {
                inventory.setItem(i, glass);
            }
        }

        FishingBountyService svc = plugin.getBountyService();
        List<FishingBountyService.DailyBounty> bounties = svc.getTodayBounties();
        PlayerFishingStats stats = plugin.getVaultStorage().getStats(player.getUniqueId());

        inventory.setItem(SLOT_HEADER, createGuiItem(Material.PAPER,
                "<gold><bold>Papan Pesanan Harian</bold></gold>",
                List.of(
                        "<gray>Tanggal WIB:</gray> <white>" + svc.getTodayKey() + "</white>",
                        "<gray>Setor ikan sesuai pesanan untuk memperoleh</gray>",
                        "<gold>Rupiah ~2.8x lipat</gold>, <aqua>Core XP</aqua>, <gray>&</gray> <yellow>Kuota Umpan</yellow>.",
                        "",
                        "<dark_gray>Pesanan direset otomatis setiap pukul 00:00 WIB.</dark_gray>"
                ), 0));

        for (int i = 0; i < bounties.size() && i < ORDER_SLOTS.length; i++) {
            FishingBountyService.DailyBounty bounty = bounties.get(i);
            int slot = ORDER_SLOTS[i];
            slotToBounty.put(slot, bounty);

            boolean claimed = stats.hasClaimedBounty(bounty.claimKey());
            int have = svc.countMatchingFishInInventory(player, bounty);
            boolean ready = !claimed && have >= bounty.requiredCount();

            List<String> lore = new ArrayList<>();
            lore.add("<gray>Target Ikan:</gray> " + bounty.targetFish().getDisplayName());
            lore.add("<gray>Jumlah:</gray> <white>" + bounty.requiredCount() + " ekor</white> <dark_gray>(Di tas: " + have + ")</dark_gray>");
            if (bounty.minWeightKg() > 0.0) {
                lore.add("<gray>Syarat Bobot:</gray> <gold>" + bounty.formatWeightReq() + "</gold>");
            }
            lore.add("");
            lore.add("<#38bdf8><bold>Hadiah Pengiriman:</bold></#38bdf8>");
            lore.add("<gray>- Rupiah:</gray> <gold><bold>Rp " + String.format("%,d", bounty.rewardRupiah()) + "</bold></gold>");
            lore.add("<gray>- Core XP:</gray> <aqua>+" + bounty.rewardCoreXp() + " XP</aqua>");
            lore.add("<gray>- Kuota Umpan:</gray> <yellow>+" + bounty.rewardBait() + " Kuota</yellow>");
            lore.add("");
            if (claimed) {
                lore.add("<green><bold>✓ SUDAH DISELESAIKAN HARI INI</bold></green>");
            } else if (ready) {
                lore.add("<green><bold>▶ KLIK / TAP UNTUK SETOR & KLAIM</bold></green>");
            } else {
                lore.add("<yellow>Tangkap ikan target lalu simpan di tas untuk klaim.</yellow>");
            }

            Material mat = claimed ? Material.LIME_DYE : bounty.targetFish().getMaterial();
            int cmd = claimed ? 0 : bounty.targetFish().getCustomModelData();
            String titlePrefix = claimed ? "<green><bold>" : (ready ? "<gold><bold>" : "<aqua><bold>");
            String titleClose = claimed ? "</bold></green>" : (ready ? "</bold></gold>" : "</bold></aqua>");
            inventory.setItem(slot, createGuiItem(mat, titlePrefix + bounty.title() + titleClose, lore, cmd));
        }

        inventory.setItem(SLOT_BACK, createGuiItem(Material.ARROW,
                "<yellow><bold>Kembali ke Profil</bold></yellow>",
                List.of("<gray>Klik untuk kembali ke menu memancing.</gray>"), 0));
    }

    public void handleClick(@NotNull InventoryClickEvent event) {
        event.setCancelled(true);
        int slot = event.getRawSlot();
        if (slot == SLOT_BACK) {
            new FishingProfileGUI(plugin, player).open();
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
            return;
        }
        FishingBountyService.DailyBounty bounty = slotToBounty.get(slot);
        if (bounty != null) {
            plugin.getBountyService().claimBounty(player, bounty);
            render();
        }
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
