package com.apexsions.chat.gui;

import com.apexsions.chat.ApexsionsChatPlugin;
import com.apexsions.core.api.IdentityFormatter;
import com.apexsions.core.api.Permissions;
import com.apexsions.core.api.PlayerChatProfile;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.List;

/**
 * 27-Slot Interactive Social & Player Action Hub.
 * Triggered by clicking on a player's chat message / ID-Card.
 */
public class SocialProfileGUI extends BaseChatGUI {

    private final ApexsionsChatPlugin plugin;
    private final Player viewer;
    private final Player target;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public SocialProfileGUI(ApexsionsChatPlugin plugin, Player viewer, Player target) {
        this.plugin = plugin;
        this.viewer = viewer;
        this.target = target;
        this.inventory = Bukkit.createInventory(this, 27, mm.deserialize(
                "<white><bold>Profil: <target></bold></white>",
                Placeholder.unparsed("target", target.getName())
        ));
        build();
    }

    private void build() {
        ItemStack border = createBorderItem();
        for (int i = 0; i < 27; i++) {
            inventory.setItem(i, border);
        }

        inventory.setItem(4, createPlayerCard());

        inventory.setItem(10, createActionItem(Material.WRITABLE_BOOK,
                "<gold>Kirim Pesan Pribadi</gold>",
                List.of("<gray>Kirim bisikan (/msg) ke " + target.getName() + ".</gray>", "<yellow>Klik untuk menulis</yellow>")));

        boolean isSelf = viewer.getUniqueId().equals(target.getUniqueId());
        boolean isStaff = viewer.hasPermission(Permissions.STAFF) || viewer.hasPermission(Permissions.ADMIN) || viewer.isOp();
        if (isSelf || isStaff) {
            org.bukkit.Location deathLoc = null;
            if (plugin.getApexsionsCoreHook() != null && plugin.getApexsionsCoreHook().isAvailable()) {
                deathLoc = plugin.getApexsionsCoreHook().getLastDeathLocation(target.getUniqueId());
            } else {
                deathLoc = target.getLastDeathLocation();
            }

            List<String> deathLore = new ArrayList<>();
            if (deathLoc != null && deathLoc.getWorld() != null) {
                double dist = viewer.getWorld().getName().equalsIgnoreCase(deathLoc.getWorld().getName())
                        ? viewer.getLocation().distance(deathLoc)
                        : -1;
                String dStr = dist >= 0 ? String.format(java.util.Locale.ROOT, "%,.1f", dist) + " blok" : "Dimensi lain (" + deathLoc.getWorld().getName() + ")";
                deathLore.add("<gray>Dimensi: <yellow>" + deathLoc.getWorld().getName() + "</yellow></gray>");
                deathLore.add("<gray>Koordinat: <gold>X " + deathLoc.getBlockX() + ", Y " + deathLoc.getBlockY() + ", Z " + deathLoc.getBlockZ() + "</gold></gray>");
                deathLore.add("<gray>Jarak: <aqua>" + dStr + "</aqua></gray>");
                deathLore.add("<yellow>Klik untuk info kompas</yellow>");
            } else {
                deathLore.add("<gray>Belum ada catatan lokasi kematian.</gray>");
            }
            inventory.setItem(11, createActionItem(Material.RECOVERY_COMPASS, "<red>Lokasi Kematian Terakhir</red>", deathLore));
        }

        inventory.setItem(12, createActionItem(Material.GOLD_INGOT,
                "<green>Ajak Barter</green>",
                List.of("<gray>Tukar item dan Rupiah dengan aman (/trade).</gray>", "<yellow>Klik untuk kirim ajakan</yellow>")));

        inventory.setItem(14, createActionItem(Material.PAPER,
                "<aqua>Kirim Surat</aqua>",
                List.of("<gray>Kirim surat ke kotak pos pemain (/mail send).</gray>", "<yellow>Klik untuk menulis</yellow>")));

        inventory.setItem(16, createActionItem(Material.REDSTONE,
                "<red>Laporkan Pemain</red>",
                List.of("<gray>Laporkan pelanggaran pemain ini ke staf (/report).</gray>", "<red>Klik untuk lapor</red>")));

        ItemStack closeBtn = new ItemStack(Material.BARRIER);
        ItemMeta meta = closeBtn.getItemMeta();
        if (meta != null) {
            meta.displayName(mm.deserialize("<red>Tutup</red>"));
            closeBtn.setItemMeta(meta);
        }
        inventory.setItem(22, closeBtn);
    }

    private ItemStack createPlayerCard() {
        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta sm = (SkullMeta) head.getItemMeta();
        if (sm != null) {
            sm.setOwningPlayer(target);
            boolean coreAvailable = plugin.getApexsionsCoreHook() != null && plugin.getApexsionsCoreHook().isAvailable();
            PlayerChatProfile profile = coreAvailable ? plugin.getApexsionsCoreHook().getPlayerChatProfile(target.getUniqueId()) : null;

            String pName = profile != null ? profile.playerName() : target.getName();
            String rankKey = coreAvailable
                    ? plugin.getApexsionsCoreHook().getPlayerRankKey(target.getUniqueId())
                    : (plugin.getLuckPermsHook() != null ? plugin.getLuckPermsHook().getPlayerRankKey(target) : "wanderer");
            boolean viewerHasPack = coreAvailable && plugin.getApexsionsCoreHook().hasCustomResourcePack(viewer.getUniqueId());
            boolean viewerIsBedrock = com.apexsions.core.resourcepack.ResourcePackTracker.isBedrockPlayer(viewer.getUniqueId());
            String rankBadge = IdentityFormatter.formatRankBadgeForViewer(rankKey, viewerHasPack, viewerIsBedrock);
            String identity = coreAvailable
                    ? plugin.getApexsionsCoreHook().getUnifiedTitleOfKingdomFormatted(target.getUniqueId())
                    : IdentityFormatter.formatTitleOfKingdomMiniMessage("Wanderer", "NONE", null, rankKey, false);
            int level = profile != null ? profile.level() : 1;
            double balance = profile != null ? profile.balanceRupiah() : 0.0;

            boolean isSelf = viewer.getUniqueId().equals(target.getUniqueId());
            boolean isStaff = viewer.hasPermission(Permissions.STAFF) || viewer.hasPermission(Permissions.ADMIN) || viewer.isOp();

            sm.displayName(mm.deserialize("<white><bold><name></bold></white>", Placeholder.unparsed("name", pName)));
            List<Component> lore = new ArrayList<>();
            lore.add(mm.deserialize("<gray>Identitas:</gray> " + identity));
            lore.add(mm.deserialize("<gray>Rank:</gray> " + rankBadge));
            lore.add(mm.deserialize("<gray>Level:</gray> <yellow>Lv. " + level + "</yellow>"));
            if (isSelf || isStaff) {
                lore.add(mm.deserialize("<gray>Saldo:</gray> <green>Rp " + String.format("%,.0f", balance) + "</green>"));
            }
            lore.add(mm.deserialize("<gray>Ping:</gray> <aqua>" + target.getPing() + "ms</aqua>"));
            sm.lore(lore);
            head.setItemMeta(sm);
        }
        return head;
    }

    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        int slot = event.getRawSlot();

        if (!target.isOnline()) {
            viewer.sendMessage(mm.deserialize("<red>Pemain target sudah keluar dari server.</red>"));
            viewer.closeInventory();
            return;
        }

        if (slot == 10) { // Whisper /msg
            viewer.closeInventory();
            com.apexsions.chat.gui.input.ChatInputGUI.openInput(
                    plugin,
                    viewer,
                    "KIRIM BISIKAN: " + target.getName(),
                    "Ketik pesan bisikan rahasia ke " + target.getName() + ":",
                    "",
                    input -> {
                        if (input.isBlank()) return;
                        viewer.performCommand("msg " + target.getName() + " " + input);
                    },
                    () -> viewer.openInventory(inventory)
            );
            viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
            return;
        }

        if (slot == 11) { // Death Coords
            boolean isSelf = viewer.getUniqueId().equals(target.getUniqueId());
            boolean isStaff = viewer.hasPermission(Permissions.STAFF) || viewer.hasPermission(Permissions.ADMIN) || viewer.isOp();
            if (!isSelf && !isStaff) {
                return;
            }
            viewer.closeInventory();
            if (isSelf) {
                viewer.performCommand("deathcoords");
            } else {
                viewer.performCommand("deathcoords " + target.getName());
            }
            viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
            return;
        }

        if (slot == 12) { // Trade
            viewer.closeInventory();
            viewer.performCommand("trade " + target.getName());
            viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
            return;
        }

        if (slot == 14) { // Mail
            viewer.closeInventory();
            com.apexsions.chat.gui.input.ChatInputGUI.openInput(
                    plugin,
                    viewer,
                    "KIRIM SURAT: " + target.getName(),
                    "Ketik isi surat resmi untuk " + target.getName() + ":",
                    "",
                    input -> {
                        if (input.isBlank()) return;
                        viewer.performCommand("mail send " + target.getName() + " " + input);
                    },
                    () -> viewer.openInventory(inventory)
            );
            viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
            return;
        }

        if (slot == 16) { // Report
            viewer.closeInventory();
            com.apexsions.chat.gui.input.ChatInputGUI.openInput(
                    plugin,
                    viewer,
                    "LAPORKAN: " + target.getName(),
                    "Ketik alasan pelaporan pemain " + target.getName() + ":",
                    "",
                    input -> {
                        if (input.isBlank()) return;
                        viewer.performCommand("report " + target.getName() + " " + input);
                    },
                    () -> viewer.openInventory(inventory)
            );
            viewer.playSound(viewer.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.8f, 1.0f);
            return;
        }

        if (slot == 22) {
            viewer.closeInventory();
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

    private ItemStack createBorderItem() {
        ItemStack item = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.empty());
            item.setItemMeta(meta);
        }
        return item;
    }
}
