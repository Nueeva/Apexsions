package com.apexsions.core.gui.admin;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.api.IdentityFormatter;
import com.apexsions.core.integration.LuckPermsHook;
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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 54-Slot Admin Rank Switcher GUI for testing all 11 official Apexsions ranks
 * (badge cards, chat formatting, nameplates, and permissions) on self or a target player.
 */
public class AdminRankSwitcherGUI implements InventoryHolder {

    private static final Map<Integer, RankSlotMeta> RANK_SLOTS = new LinkedHashMap<>();

    static {
        // Row 2 (Slots 11..16): Tier V, IV, III (Staff & Authority)
        RANK_SLOTS.put(11, new RankSlotMeta("ancestor", Material.NETHER_STAR, "Tier V · Pendiri"));
        RANK_SLOTS.put(12, new RankSlotMeta("architect", Material.AMETHYST_CLUSTER, "Tier IV · Dewan Otoritas"));
        RANK_SLOTS.put(13, new RankSlotMeta("overseer", Material.ENDER_EYE, "Tier IV · Dewan Otoritas"));
        RANK_SLOTS.put(14, new RankSlotMeta("duke", Material.PINK_TULIP, "Tier IV · Dewan Otoritas"));
        RANK_SLOTS.put(15, new RankSlotMeta("warden", Material.SHIELD, "Tier III · Head Staff"));
        RANK_SLOTS.put(16, new RankSlotMeta("herald", Material.WRITABLE_BOOK, "Tier III · Staff / Mod"));

        // Row 3 (Slots 20..24): Tier II (Donator Ranks)
        RANK_SLOTS.put(20, new RankSlotMeta("sions", Material.BEACON, "Tier II · Apex Donator"));
        RANK_SLOTS.put(21, new RankSlotMeta("emperor", Material.NETHERITE_SWORD, "Tier II · Donator Tier 4"));
        RANK_SLOTS.put(22, new RankSlotMeta("sovereign", Material.GOLD_BLOCK, "Tier II · Donator Tier 3"));
        RANK_SLOTS.put(23, new RankSlotMeta("archon", Material.DIAMOND, "Tier II · Donator Tier 2"));
        RANK_SLOTS.put(24, new RankSlotMeta("ascendant", Material.EMERALD, "Tier II · Donator Tier 1"));

        // Row 4 (Slot 31): Tier I (Default Citizen)
        RANK_SLOTS.put(31, new RankSlotMeta("wanderer", Material.COMPASS, "Tier I · Warga Standar"));
    }

    private record RankSlotMeta(String rankKey, Material icon, String tierLabel) {}

    private final ApexsionsCorePlugin plugin;
    private final Player admin;
    private final Player target;
    private final boolean returnToInspector;
    private final Inventory inventory;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public AdminRankSwitcherGUI(ApexsionsCorePlugin plugin, Player admin) {
        this(plugin, admin, admin, false);
    }

    public AdminRankSwitcherGUI(ApexsionsCorePlugin plugin, Player admin, Player target, boolean returnToInspector) {
        this.plugin = plugin;
        this.admin = admin;
        this.target = target != null ? target : admin;
        this.returnToInspector = returnToInspector;
        String title = this.target.getUniqueId().equals(admin.getUniqueId())
                ? "<#1e293b><bold>Rank Switcher · Mode Uji Diri</bold></#1e293b>"
                : "<#1e293b><bold>Rank Switcher · " + mm.escapeTags(this.target.getName()) + "</bold></#1e293b>";
        this.inventory = Bukkit.createInventory(this, 54, mm.deserialize(title));
        buildGUI();
    }

    public void open() {
        buildGUI();
        admin.openInventory(inventory);
    }

    public void buildGUI() {
        inventory.clear();

        ItemStack border = createGlass(Material.BLACK_STAINED_GLASS_PANE, "<dark_gray> </dark_gray>");
        ItemStack accent = createGlass(Material.YELLOW_STAINED_GLASS_PANE, "<dark_gray> </dark_gray>");
        ItemStack fill = createGlass(Material.GRAY_STAINED_GLASS_PANE, "<dark_gray> </dark_gray>");

        for (int i = 0; i < 54; i++) {
            if (i < 9 || i >= 45 || i % 9 == 0 || i % 9 == 8) {
                inventory.setItem(i, border);
            } else {
                inventory.setItem(i, fill);
            }
        }
        inventory.setItem(1, accent);
        inventory.setItem(7, accent);
        inventory.setItem(46, accent);
        inventory.setItem(52, accent);

        boolean isSelf = target.getUniqueId().equals(admin.getUniqueId());
        boolean viewerHasPack = plugin.getApi() != null && plugin.getApi().hasCustomResourcePack(admin.getUniqueId());
        boolean viewerIsBedrock = com.apexsions.core.resourcepack.ResourcePackTracker.isBedrockPlayer(admin.getUniqueId());
        LuckPermsHook lp = plugin.getLuckPermsHook();
        String currentRank = (lp != null) ? lp.getPlayerRankKey(target) : "wanderer";
        String currentBadge = IdentityFormatter.formatRankBadgeForViewer(currentRank, viewerHasPack, viewerIsBedrock);

        // Header Slot 4: Status & Info
        List<String> headerLore = new ArrayList<>();
        headerLore.add("<gray>Target:</gray> <white>" + mm.escapeTags(target.getName()) + (isSelf ? " <aqua>(Diri Sendiri)</aqua>" : "") + "</white>");
        headerLore.add("<gray>Rank Saat Ini:</gray> " + currentBadge + " <dark_gray>(" + IdentityFormatter.getRankPlainName(currentRank) + ")</dark_gray>");
        headerLore.add("<gray>LuckPerms:</gray> " + (lp != null && lp.isAvailable() ? "<green>Terhubung</green>" : "<red>Tidak Aktif</red>"));
        if (isSelf && lp != null && lp.hasActiveRankTest(admin.getUniqueId())) {
            String orig = lp.getOriginalTestRank(admin.getUniqueId()).orElse("ancestor");
            headerLore.add("<yellow>Mode Uji Aktif · Rank Asli:</yellow> " + IdentityFormatter.formatRankBadgeForViewer(orig, viewerHasPack));
        }
        headerLore.add("");
        headerLore.add("<gray>Klik salah satu dari 12 rank di bawah untuk</gray>");
        headerLore.add("<gray>langsung mengganti rank & melihat visual card-nya.</gray>");
        inventory.setItem(4, createItem(Material.NAME_TAG, "<#f5c542><bold>Panel Uji & Switch Rank</bold></#f5c542>", headerLore, false));

        // 12 Official Rank Cards
        for (Map.Entry<Integer, RankSlotMeta> entry : RANK_SLOTS.entrySet()) {
            RankSlotMeta meta = entry.getValue();
            boolean active = currentRank.equalsIgnoreCase(meta.rankKey())
                    || (meta.rankKey().equals("wanderer") && currentRank.equalsIgnoreCase("default"));
            String badge = IdentityFormatter.formatRankBadgeForViewer(meta.rankKey(), viewerHasPack, viewerIsBedrock);
            String plainName = IdentityFormatter.getRankPlainName(meta.rankKey());
            String hex = IdentityFormatter.getRankHex(meta.rankKey());
            String pillFallback = IdentityFormatter.formatRankPillFallbackMiniMessage(meta.rankKey());

            List<String> lore = new ArrayList<>();
            lore.add("<gray>Kategori:</gray> <white>" + meta.tierLabel() + "</white>");
            lore.add("<gray>Visual Card:</gray> " + badge);
            lore.add("<gray>Fallback Pill:</gray> " + pillFallback);
            lore.add("<gray>ID Group:</gray> <white>" + meta.rankKey() + "</white>");
            lore.add("");
            if (active) {
                lore.add("<green><bold>● Rank Aktif Saat Ini</bold></green>");
            } else {
                lore.add("<#f5c542>Klik untuk beralih ke " + plainName + "</#f5c542>");
            }

            inventory.setItem(entry.getKey(), createItem(
                    meta.icon(),
                    badge + " <" + hex + "><bold>" + plainName + "</bold></" + hex + ">",
                    lore,
                    active
            ));
        }

        // Slot 47: Restore Original Rank (for self-testing)
        if (isSelf && lp != null && lp.hasActiveRankTest(admin.getUniqueId())) {
            String orig = lp.getOriginalTestRank(admin.getUniqueId()).orElse("ancestor");
            String origBadge = IdentityFormatter.formatRankBadgeForViewer(orig, viewerHasPack);
            inventory.setItem(47, createItem(
                    Material.TOTEM_OF_UNDYING,
                    "<green><bold>Kembalikan Rank Asli</bold></green>",
                    List.of(
                            "<gray>Rank Asli Anda:</gray> " + origBadge,
                            "<gray>Klik untuk kembali ke rank semula.</gray>",
                            "<dark_gray>(Otomatis kembali juga saat logout)</dark_gray>"
                    ),
                    true
            ));
        }

        // Slot 48: Preview All 12 Cards in Chat
        inventory.setItem(48, createItem(
                Material.PAINTING,
                "<aqua><bold>Preview Semua 12 Rank Card di Chat</bold></aqua>",
                List.of(
                        "<gray>Tampilkan seluruh 12 rank badge card</gray>",
                        "<gray>(Ancestor s/d Wanderer) di chat pribadi Anda.</gray>"
                ),
                false
        ));

        // Slot 49: Back / Close
        inventory.setItem(49, createItem(
                Material.ARROW,
                "<#f5c542><bold>Kembali</bold></#f5c542>",
                List.of("<gray>Kembali ke menu admin sebelumnya.</gray>"),
                false
        ));

        // Slot 51: Switch Target (choose another online player via chat or self)
        if (isSelf) {
            inventory.setItem(51, createItem(
                    Material.PLAYER_HEAD,
                    "<light_purple><bold>Ganti Target Pemain</bold></light_purple>",
                    List.of(
                            "<gray>Klik untuk memilih pemain lain</gray>",
                            "<gray>atau gunakan <yellow>/ac rank <player></yellow>.</gray>"
                    ),
                    false
            ));
        } else {
            inventory.setItem(51, createItem(
                    Material.PLAYER_HEAD,
                    "<light_purple><bold>Uji Rank Diri Sendiri</bold></light_purple>",
                    List.of("<gray>Klik untuk beralih ke mode uji diri sendiri.</gray>"),
                    false
            ));
        }
    }

    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        if (event.getClickedInventory() == null || !event.getClickedInventory().equals(inventory)) {
            return;
        }
        int slot = event.getRawSlot();
        boolean isSelf = target.getUniqueId().equals(admin.getUniqueId());
        LuckPermsHook lp = plugin.getLuckPermsHook();

        if (slot == 49) {
            admin.playSound(admin.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.0f);
            if (returnToInspector && target.isOnline()) {
                new PlayerInspectorGUI(plugin, admin, target).open();
            } else if (admin.hasPermission(com.apexsions.core.api.Permissions.ADMIN_GUI) || admin.isOp()) {
                new MasterAdminGUI(plugin, admin).open();
            } else {
                admin.closeInventory();
            }
            return;
        }

        if (slot == 48) {
            admin.playSound(admin.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
            boolean hasPack = plugin.getApi() != null && plugin.getApi().hasCustomResourcePack(admin.getUniqueId());
            admin.sendMessage(mm.deserialize("<#f5c542><bold>Preview 12 Rank Card Apexsions</bold></#f5c542> <dark_gray>(" + (hasPack ? "Resource Pack Aktif" : "Fallback Pill") + ")</dark_gray>"));
            for (String key : LuckPermsHook.OFFICIAL_RANKS) {
                String badge = IdentityFormatter.formatRankBadgeForViewer(key, hasPack);
                String[] nameTags = IdentityFormatter.getChatPlayerNameTags(key);
                admin.sendMessage(mm.deserialize(" " + badge + " " + nameTags[0] + mm.escapeTags(admin.getName()) + nameTags[1] + " <dark_gray>›</dark_gray> <" + IdentityFormatter.getChatMessageColorHex(key) + ">Contoh tampilan chat " + IdentityFormatter.getRankPlainName(key) + "</" + IdentityFormatter.getChatMessageColorHex(key) + ">"));
            }
            return;
        }

        if (slot == 47 && isSelf && lp != null && lp.hasActiveRankTest(admin.getUniqueId())) {
            admin.playSound(admin.getLocation(), Sound.BLOCK_BEACON_DEACTIVATE, 0.8f, 1.4f);
            lp.restoreOriginalRank(admin.getUniqueId()).thenAccept(ok -> {
                if (!plugin.isEnabled()) return;
                Bukkit.getScheduler().runTask(plugin, () -> {
                    if (!admin.isOnline()) return;
                    if (ok) {
                        String restored = lp.getPlayerRankKey(admin);
                        boolean hasPack = plugin.getApi() != null && plugin.getApi().hasCustomResourcePack(admin.getUniqueId());
                        admin.sendMessage(mm.deserialize("<#f5c542>Rank Tester</#f5c542> <dark_gray>·</dark_gray> <green>Rank asli dipulihkan ke </green>" + IdentityFormatter.formatRankBadgeForViewer(restored, hasPack)));
                        buildGUI();
                    } else {
                        admin.sendMessage(mm.deserialize("<#f5c542>Rank Tester</#f5c542> <dark_gray>·</dark_gray> <red>Gagal memulihkan rank asli.</red>"));
                    }
                });
            });
            return;
        }

        if (slot == 51) {
            admin.playSound(admin.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
            if (!isSelf) {
                new AdminRankSwitcherGUI(plugin, admin, admin, false).open();
            } else if (plugin.getAdminChatInputManager() != null) {
                plugin.getAdminChatInputManager().startSession(
                        admin,
                        "Ketik nama pemain online untuk ubah rank-nya:",
                        input -> {
                            Player found = com.apexsions.core.util.PlayerResolver.resolveOnline(input.trim());
                            if (found == null) {
                                admin.sendMessage(mm.deserialize("<#f5c542>Rank Switcher</#f5c542> <dark_gray>·</dark_gray> <red>Pemain tidak ditemukan atau sedang offline.</red>"));
                                open();
                            } else {
                                new AdminRankSwitcherGUI(plugin, admin, found, false).open();
                            }
                        },
                        this::open
                );
            }
            return;
        }

        RankSlotMeta rankMeta = RANK_SLOTS.get(slot);
        if (rankMeta == null) return;

        if (lp == null || !lp.isAvailable()) {
            admin.playSound(admin.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.8f, 1.0f);
            admin.sendMessage(mm.deserialize("<#f5c542>Rank Switcher</#f5c542> <dark_gray>·</dark_gray> <red>LuckPerms tidak aktif di server ini.</red>"));
            return;
        }
        if (!target.isOnline()) {
            admin.sendMessage(mm.deserialize("<#f5c542>Rank Switcher</#f5c542> <dark_gray>·</dark_gray> <red>Target pemain sudah offline.</red>"));
            admin.closeInventory();
            return;
        }

        admin.playSound(admin.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.9f, 1.3f);
        var future = isSelf
                ? lp.switchSelfRankForTest(admin, rankMeta.rankKey())
                : lp.setPlayerRankAsync(target.getUniqueId(), rankMeta.rankKey());

        future.thenAccept(ok -> {
            if (!plugin.isEnabled()) return;
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (!admin.isOnline()) return;
                if (ok) {
                    boolean hasPack = plugin.getApi() != null && plugin.getApi().hasCustomResourcePack(admin.getUniqueId());
                    String badge = IdentityFormatter.formatRankBadgeForViewer(rankMeta.rankKey(), hasPack);
                    String plain = IdentityFormatter.getRankPlainName(rankMeta.rankKey());
                    if (isSelf) {
                        admin.sendMessage(mm.deserialize("<#f5c542>Rank Tester</#f5c542> <dark_gray>·</dark_gray> <green>Rank diubah ke </green>" + badge + " <white>(" + plain + ")</white><gray>. Gunakan <yellow>/ac rank restore</yellow> untuk kembali.</gray>"));
                    } else {
                        admin.sendMessage(mm.deserialize("<#f5c542>Rank Switcher</#f5c542> <dark_gray>·</dark_gray> <green>Rank <white>" + mm.escapeTags(target.getName()) + "</white> diubah ke </green>" + badge + " <white>(" + plain + ")</white>"));
                    }
                    buildGUI();
                } else {
                    admin.sendMessage(mm.deserialize("<#f5c542>Rank Switcher</#f5c542> <dark_gray>·</dark_gray> <red>Gagal mengganti rank via LuckPerms.</red>"));
                }
            });
        });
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
