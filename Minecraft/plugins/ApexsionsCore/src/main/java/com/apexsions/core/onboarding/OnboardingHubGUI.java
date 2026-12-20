package com.apexsions.core.onboarding;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.cosmetics.gui.CosmeticsMainGUI;
import com.apexsions.core.daily.DailyRewardGUI;
import com.apexsions.core.daily.DailyRewardManager;
import com.apexsions.core.gui.event.EventCalendarGUI;
import com.apexsions.core.phase.PhaseGateManager;
import com.apexsions.core.player.PlayerData;
import com.apexsions.core.region.Region;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Clean, Bedrock-safe 27-slot Main Hub GUI (/menu, /panduan, Guide Compass).
 * Eliminates command memorization in the critical first 5 minutes for Java &amp; Bedrock players.
 */
public class OnboardingHubGUI implements Listener {

    private final ApexsionsCorePlugin plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public OnboardingHubGUI(@NotNull ApexsionsCorePlugin plugin) {
        this.plugin = plugin;
    }

    public static final class HubHolder implements InventoryHolder {
        private Inventory inventory;

        public void setInventory(Inventory inventory) {
            this.inventory = inventory;
        }

        @Override
        public @NotNull Inventory getInventory() {
            return inventory;
        }
    }

    public void open(@NotNull Player player) {
        HubHolder holder = new HubHolder();
        boolean viewerHasPack = plugin.getApi() != null && plugin.getApi().hasCustomResourcePack(player.getUniqueId());
        Component title = com.apexsions.core.ui.UiHudGlyphs.buildPaintedMenuTitle(
                "hub",
                "<#1e293b><bold>Menu Utama Apexsions</bold></#1e293b>",
                viewerHasPack
        );
        Inventory inv = Bukkit.createInventory(holder, 27, title);
        holder.setInventory(inv);

        ItemStack bg = com.apexsions.core.ui.UiHudGlyphs.createMenuFiller(viewerHasPack, Material.GRAY_STAINED_GLASS_PANE);
        ItemStack border = com.apexsions.core.ui.UiHudGlyphs.createMenuFiller(viewerHasPack, Material.BLACK_STAINED_GLASS_PANE);
        for (int i = 0; i < 27; i++) {
            inv.setItem(i, bg);
        }
        int[] borderSlots = {0, 1, 7, 8, 9, 17, 18, 19, 25, 26};
        for (int s : borderSlots) {
            inv.setItem(s, border);
        }

        Optional<PlayerData> dataOpt = plugin.getPlayerDataService() != null
                ? plugin.getPlayerDataService().getCached(player.getUniqueId())
                : Optional.empty();
        PlayerData data = dataOpt.orElse(null);
        boolean hasKingdom = data != null && data.hasRegion();
        String kingdomLabel = "<yellow>Belum Memilih</yellow>";
        if (hasKingdom && plugin.getRegionManager() != null) {
            kingdomLabel = plugin.getRegionManager().getRegion(data.getRegionId())
                    .map(Region::getDisplayName)
                    .orElse("<yellow>Belum Memilih</yellow>");
        }
        int playerLevel = data != null ? data.getLevel() : 1;

        // Slot 10: Kingdom (Step 1 highlight if unpledged)
        if (!hasKingdom) {
            inv.setItem(10, makeItem(Material.NETHER_STAR,
                    "<#f5c542><bold>✦ Pilih Kerajaanmu</bold></#f5c542>",
                    "<green><bold>LANGKAH 1 · WAJIB</bold></green>",
                    "<gray>Pilih sumpah setia ke <gold>Zenithar</gold>,</gray>",
                    "<gray><red>Solterra</red>, atau <aqua>Sylvamoor</aqua>.</gray>",
                    "",
                    "<yellow>Klik untuk memilih kerajaan</yellow>"));
        } else {
            inv.setItem(10, makeItem(Material.GOLD_BLOCK,
                    "<#f5c542><bold>Menu Kerajaan</bold></#f5c542>",
                    "<gray>Kerajaanmu: " + kingdomLabel + "</gray>",
                    "<gray>Pulang ke ibukota, cek status & RTP.</gray>",
                    "",
                    "<yellow>Klik untuk membuka /kingdom</yellow>"));
        }

        // Slot 11: Land Claim
        inv.setItem(11, makeItem(Material.IRON_PICKAXE,
                "<green><bold>Klaim Lahan Aman</bold></green>",
                "<gray>Lindungi rumah, ladang, dan petimu</gray>",
                "<gray>dari griefing dengan sistem chunk.</gray>",
                "",
                "<yellow>Klik untuk membuka /claim</yellow>"));

        // Slot 12: Shop & Auction House
        inv.setItem(12, makeItem(Material.EMERALD,
                "<#2ecc71><bold>Toko & Lelang</bold></#2ecc71>",
                "<gray>Jual beli hasil tambang, panen,</gray>",
                "<gray>dan barang langka antar-pemain.</gray>",
                "",
                "<green>Klik Kiri:</green> <white>Buka Toko (/shop)</white>",
                "<aqua>Klik Kanan:</aqua> <white>Buka Lelang (/ah)</white>"));

        // Slot 13: Profile, Level & Starter Kits
        inv.setItem(13, makeItem(Material.IRON_CHESTPLATE,
                "<gold><bold>Profil RPG & Kit Awal</bold></gold>",
                "<gray>Level saat ini: <gold><bold>Lv." + playerLevel + "</bold></gold> <dark_gray>/ 100</dark_gray></gray>",
                "<gray>Lihat hadiah milestone & klaim kit awal.</gray>",
                "",
                "<green>Klik Kiri:</green> <white>Profil & Hadiah (/level)</white>",
                "<aqua>Klik Kanan:</aqua> <white>Ambil Kit (/kits)</white>"));

        // Slot 14: 3D Fishing
        inv.setItem(14, makeItem(Material.FISHING_ROD,
                "<aqua><bold>Memancing 3D & Bounty</bold></aqua>",
                "<gray>Tangkap 36 spesies ikan 3D custom,</gray>",
                "<gray>kumpulkan Aura Komunitas & misi harian.</gray>",
                "",
                "<green>Klik Kiri:</green> <white>Menu Pancing (/fish)</white>",
                "<aqua>Klik Kanan:</aqua> <white>Misi Ikan (/fish bounty)</white>"));

        // Slot 15: Daily Streak & Live Events
        DailyRewardManager dailyMgr = plugin.getDailyRewardManager();
        boolean dailyReady = dailyMgr != null && dailyMgr.canClaimToday(player.getUniqueId());
        inv.setItem(15, makeItem(Material.CHEST,
                "<yellow><bold>Hadiah Harian & Event</bold></yellow>",
                dailyReady
                        ? "<green><bold>● HADIAH HARI INI SIAP DIKLAIM!</bold></green>"
                        : "<gray>Hadiah hari ini sudah diklaim.</gray>",
                "<gray>Klaim streak 7 hari & cek jadwal event.</gray>",
                "",
                "<green>Klik Kiri:</green> <white>Hadiah Harian (/daily)</white>",
                "<aqua>Klik Kanan:</aqua> <white>Kalender Event (/events)</white>"));

        // Slot 16: 3D Cosmetics & Titles
        inv.setItem(16, makeItem(Material.FEATHER,
                "<light_purple><bold>Kosmetik 3D & Gelar</bold></light_purple>",
                "<gray>Pakai sayap, mahkota, aura pixel,</gray>",
                "<gray>dan gelar kehormatan karaktermu.</gray>",
                "",
                "<green>Klik Kiri:</green> <white>Kosmetik (/cosmetics)</white>",
                "<aqua>Klik Kanan:</aqua> <white>Gelar (/titles)</white>"));

        // Slot 21: Wilderness RTP
        inv.setItem(21, makeItem(Material.COMPASS,
                "<aqua><bold>Jelajah Alam Liar (RTP)</bold></aqua>",
                "<gray>Teleport acak ke alam liar yang aman</gray>",
                "<gray>di dalam teritori kerajaanmu.</gray>",
                "",
                "<yellow>Klik untuk menjalankan /rtp</yellow>"));

        // Slot 22: World Phase & Community Info
        PhaseGateManager phaseMgr = plugin.getPhaseGateManager();
        String phaseTitle = phaseMgr != null ? phaseMgr.getPhaseDisplayName() : "Fase 1 · Overworld";
        String netherState = (phaseMgr != null && phaseMgr.isNetherLocked()) ? "<red>Tersegel</red>" : "<green>Terbuka</green>";
        String endState = (phaseMgr != null && phaseMgr.isEndLocked()) ? "<red>Tersegel</red>" : "<green>Terbuka</green>";
        inv.setItem(22, makeItem(Material.BOOK,
                "<#f5c542><bold>Status Fase & Info Komunitas</bold></#f5c542>",
                "<gray>Era: <white>" + phaseTitle + "</white></gray>",
                "<gray>Gerbang Nether: " + netherState + " <dark_gray>|</dark_gray> The End: " + endState + "</gray>",
                "",
                "<gray>Web: <aqua>web.apexsions.com</aqua></gray>",
                "<gray>Discord: <light_purple>discord.gg/4HzntXKYXg</light_purple></gray>",
                "",
                "<yellow>Klik untuk kirim tautan ke chat</yellow>"));

        // Slot 23: Close
        inv.setItem(23, makeItem(Material.BARRIER,
                "<red><bold>Tutup Menu</bold></red>",
                "<gray>Klik untuk menutup menu utama.</gray>"));

        player.openInventory(inv);
        if (player.getLocation() != null) {
            player.playSound(player.getLocation(), "minecraft:ui.button.click", 0.55f, 1.15f);
        }

        if (plugin.getOnboardingManager() != null) {
            plugin.getOnboardingManager().triggerFirstMenuOpen(player);
        }
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof HubHolder)) {
            return;
        }
        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (event.getClickedInventory() == null || event.getClickedInventory() != event.getView().getTopInventory()) {
            return;
        }

        int slot = event.getSlot();
        boolean rightClick = event.isRightClick();

        switch (slot) {
            case 10 -> { // Kingdom
                boolean hasKingdom = plugin.getPlayerDataService() != null
                        && plugin.getPlayerDataService().getCached(player.getUniqueId()).map(PlayerData::hasRegion).orElse(false);
                if (!hasKingdom) {
                    plugin.getRegionSelectionGUI().open(player);
                } else {
                    plugin.getKingdomNavigationGUI().open(player);
                }
            }
            case 11 -> { // Land Claim
                if (plugin.getClaimGUI() != null) {
                    plugin.getClaimGUI().open(player);
                } else {
                    player.closeInventory();
                    player.performCommand("claim");
                }
            }
            case 12 -> { // Shop / AH
                player.closeInventory();
                player.performCommand(rightClick ? "ah" : "shop");
            }
            case 13 -> { // Profile / Kits
                if (rightClick) {
                    player.closeInventory();
                    player.performCommand("kits");
                } else if (plugin.getKingdomProfileGUI() != null) {
                    plugin.getKingdomProfileGUI().open(player);
                } else {
                    player.closeInventory();
                    player.performCommand("level");
                }
            }
            case 14 -> { // Fishing
                player.closeInventory();
                player.performCommand(rightClick ? "fish bounty" : "fish");
            }
            case 15 -> { // Daily / Events
                if (rightClick) {
                    new EventCalendarGUI(plugin, player).open();
                } else if (plugin.getDailyRewardManager() != null) {
                    new DailyRewardGUI(plugin, plugin.getDailyRewardManager(), player).open();
                } else {
                    player.closeInventory();
                    player.performCommand("daily");
                }
            }
            case 16 -> { // Cosmetics / Titles
                if (rightClick) {
                    player.closeInventory();
                    player.performCommand("titles");
                } else {
                    new CosmeticsMainGUI(plugin, player).open();
                }
            }
            case 21 -> { // RTP
                player.closeInventory();
                boolean hasKingdom = plugin.getPlayerDataService() != null
                        && plugin.getPlayerDataService().getCached(player.getUniqueId()).map(PlayerData::hasRegion).orElse(false);
                if (!hasKingdom) {
                    player.sendMessage(mm.deserialize("<#f5c542>Panduan</#f5c542> <dark_gray>·</dark_gray> <yellow>Pilih kerajaan dulu sebelum menggunakan /rtp!</yellow>"));
                    plugin.getRegionSelectionGUI().open(player);
                } else if (plugin.getKingdomRtpService() != null) {
                    plugin.getKingdomRtpService().executeRtp(player);
                }
            }
            case 22 -> { // Phase & Community Links
                player.closeInventory();
                player.sendMessage(mm.deserialize(
                        "<#f5c542>Apexsions</#f5c542> <dark_gray>·</dark_gray> <gray>Discord: </gray><light_purple><click:open_url:'https://discord.gg/4HzntXKYXg'><hover:show_text:'<yellow>Buka Discord Resmi Apexsions</yellow>'>discord.gg/4HzntXKYXg</hover></click></light_purple> <dark_gray>|</dark_gray> <gray>Web: </gray><aqua><click:open_url:'https://web.apexsions.com'><hover:show_text:'<yellow>Buka Portal Web Apexsions</yellow>'>web.apexsions.com</hover></click></aqua>"));
            }
            case 23 -> { // Close
                player.closeInventory();
                if (player.getLocation() != null) {
                    player.playSound(player.getLocation(), "minecraft:ui.button.click", 0.5f, 0.85f);
                }
            }
            default -> {
                // Decorative slot
            }
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder() instanceof HubHolder) {
            event.setCancelled(true);
        }
    }

    private ItemStack makeItem(Material material, String name, String... loreLines) {
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.displayName(mm.deserialize(name));
            if (loreLines.length > 0) {
                List<Component> lore = new ArrayList<>(loreLines.length);
                for (String line : loreLines) {
                    lore.add(line == null || line.isBlank() ? Component.empty() : mm.deserialize(line));
                }
                meta.lore(lore);
            }
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS);
            stack.setItemMeta(meta);
        }
        return stack;
    }
}
