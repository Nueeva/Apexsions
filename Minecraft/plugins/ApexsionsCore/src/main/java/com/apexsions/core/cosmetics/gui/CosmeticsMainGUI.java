package com.apexsions.core.cosmetics.gui;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.cosmetics.CosmeticItem;
import com.apexsions.core.cosmetics.CosmeticType;
import com.apexsions.core.cosmetics.CosmeticsManager;
import com.apexsions.core.resourcepack.ResourcePackTracker;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.jetbrains.annotations.NotNull;

import java.util.*;

/**
 * V5.2 54-Slot Paginated 6-Tab Cosmetics GUI (Java Custom Icons + Bedrock Expressive Fallback Icons).
 *
 * Features:
 * - High-contrast dark title readable on vanilla grey chest headers.
 * - Slot 4 Active Loadout Summary using cached PlayerProfile (0ms, zero Mojang lookup blocking) + Shift-Click Clear All.
 * - All 6 tabs & all items use bespoke custom pixel/3D icons on Java, and expressive colored vanilla icons on Bedrock.
 */
public class CosmeticsMainGUI implements InventoryHolder {

    private static final int[] DISPLAY_SLOTS = new int[]{
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34
    };

    private final ApexsionsCorePlugin plugin;
    private final Player player;
    private final boolean returnToAdminHub;
    private final boolean bedrockViewer;
    private final boolean viewerHasPack;
    private final Inventory inventory;
    private final MiniMessage mm = MiniMessage.miniMessage();
    private CosmeticType activeTab = CosmeticType.WINGS;
    private int page = 0;
    private final Map<Integer, CosmeticItem> slotItemMap = new HashMap<>();

    public CosmeticsMainGUI(ApexsionsCorePlugin plugin, Player player) {
        this(plugin, player, false);
    }

    public CosmeticsMainGUI(ApexsionsCorePlugin plugin, Player player, boolean returnToAdminHub) {
        this.plugin = plugin;
        this.player = player;
        this.returnToAdminHub = returnToAdminHub;
        this.bedrockViewer = ResourcePackTracker.isBedrockPlayer(player.getUniqueId());
        this.viewerHasPack = !this.bedrockViewer && plugin.getApi() != null && plugin.getApi().hasCustomResourcePack(player.getUniqueId());
        Component title = com.apexsions.core.ui.UiHudGlyphs.buildPaintedMenuTitle(
                "cosmetics",
                "<#f5c542><bold>Lemari Kosmetik</bold></#f5c542>",
                viewerHasPack
        );
        this.inventory = Bukkit.createInventory(this, 54, title);
        buildGUI();
    }

    public void open() {
        buildGUI();
        player.openInventory(inventory);
    }

    public void buildGUI() {
        inventory.clear();
        slotItemMap.clear();

        ItemStack border = com.apexsions.core.ui.UiHudGlyphs.createMenuFiller(viewerHasPack, Material.BLACK_STAINED_GLASS_PANE);
        for (int i = 0; i < 54; i++) {
            if (i < 9 || i >= 45 || i % 9 == 0 || i % 9 == 8) {
                inventory.setItem(i, border);
            }
        }

        // --- 6 CATEGORY TABS (Slots 1, 2, 3, 5, 6, 7) + SLOT 4 ACTIVE LOADOUT SUMMARY ---
        inventory.setItem(1, createTabItem(Material.PAPER, 7001, Material.ELYTRA, "<#f5c542><bold>Sayap & Jubah</bold></#f5c542>", activeTab == CosmeticType.WINGS));
        inventory.setItem(2, createTabItem(Material.PAPER, 7101, Material.GOLDEN_HELMET, "<gold><bold>Mahkota & Halo</bold></gold>", activeTab == CosmeticType.HEAD));
        inventory.setItem(3, createTabItem(Material.PAPER, 7152, Material.DIAMOND_CHESTPLATE, "<light_purple><bold>Skin Armor</bold></light_purple>", activeTab == CosmeticType.ARMOR_SKIN));
        inventory.setItem(4, createLoadoutSummaryHead());
        inventory.setItem(5, createTabItem(Material.PAPER, 7202, Material.NETHER_STAR, "<yellow><bold>Aura Tubuh</bold></yellow>", activeTab == CosmeticType.AURA));
        inventory.setItem(6, createTabItem(Material.PAPER, 7171, Material.GOLDEN_BOOTS, "<aqua><bold>Jejak Kaki</bold></aqua>", activeTab == CosmeticType.TRAIL));
        inventory.setItem(7, createTabItem(Material.PAPER, 7181, Material.NETHERITE_SWORD, "<red><bold>Efek Kill</bold></red>", activeTab == CosmeticType.KILL_EFFECT));

        CosmeticsManager cm = plugin.getCosmeticsManager();
        String currentActiveId = cm.getActiveCosmeticId(player.getUniqueId(), activeTab);
        List<CosmeticItem> items = cm.getCosmeticsByType(activeTab);
        int perPage = DISPLAY_SLOTS.length;
        int totalPages = Math.max(1, (int) Math.ceil(items.size() / (double) perPage));
        page = Math.max(0, Math.min(page, totalPages - 1));

        int start = page * perPage;
        for (int i = 0; i < perPage && (start + i) < items.size(); i++) {
            int slot = DISPLAY_SLOTS[i];
            CosmeticItem item = items.get(start + i);
            slotItemMap.put(slot, item);

            boolean unlocked = cm.isCosmeticUnlocked(player, item);
            boolean equipped = (currentActiveId != null && currentActiveId.equalsIgnoreCase(item.getId()));

            ItemStack displayItem = buildItemIconForViewer(item);
            ItemMeta meta = displayItem.getItemMeta();
            if (meta != null) {
                meta.displayName(mm.deserialize("<!i>" + item.getDisplayName()));
                meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_DYE);
                if (equipped) {
                    meta.setEnchantmentGlintOverride(true);
                }
                List<Component> lore = new ArrayList<>();
                lore.add(mm.deserialize("<!i><gray>" + item.getDescription() + "</gray>"));
                lore.add(Component.empty());

                if (item.getCondition() != null) {
                    lore.add(mm.deserialize("<!i>" + item.getCondition().getDescription()));
                }
                lore.add(Component.empty());
                if (equipped) {
                    lore.add(mm.deserialize("<!i><green><bold>✦ Sedang Dipakai</bold></green>"));
                    lore.add(mm.deserialize("<!i><yellow>Klik untuk melepas kosmetik ini</yellow>"));
                } else if (unlocked) {
                    lore.add(mm.deserialize("<!i><aqua><bold>Terbuka</bold></aqua>"));
                    lore.add(mm.deserialize("<!i><yellow>Klik untuk memakai kosmetik ini</yellow>"));
                } else {
                    lore.add(mm.deserialize("<!i><red><bold>Terkunci</bold></red>"));
                    lore.add(mm.deserialize("<!i><gray>Buka via syarat di atas, Crate Key, atau Webstore.</gray>"));
                }
                meta.lore(lore);
                displayItem.setItemMeta(meta);
            }
            inventory.setItem(slot, displayItem);
        }

        if (page > 0) {
            inventory.setItem(46, createSimpleBtn(Material.ARROW, "<yellow><bold>Halaman Sebelumnya</bold></yellow>", "<gray>Hal " + page + " / " + totalPages + "</gray>"));
        }
        if (page + 1 < totalPages) {
            inventory.setItem(52, createSimpleBtn(Material.ARROW, "<yellow><bold>Halaman Berikutnya</bold></yellow>", "<gray>Hal " + (page + 2) + " / " + totalPages + "</gray>"));
        }

        boolean hmcActive = !bedrockViewer && plugin.getCosmeticDisplayManager() != null && plugin.getCosmeticDisplayManager().isHmcActive();
        inventory.setItem(47, createSimpleBtn(Material.ARMOR_STAND, "<#f5c542><bold>Koleksi Set Penuh</bold></#f5c542>",
                "<gray>Pasang 1-klik set Sayap, Mahkota, Armor, & Aura!</gray>"));
        inventory.setItem(48, createSimpleBtn(Material.LAVA_BUCKET, "<red><bold>Lepas Kategori Ini</bold></red>",
                "<gray>Matikan kosmetik yang aktif di tab ini (Hal " + (page + 1) + "/" + totalPages + ").</gray>"));
        if (hmcActive) {
            inventory.setItem(49, createSimpleBtn(Material.ARMOR_STAND, "<aqua><bold>Wardrobe (Putar Karakter)</bold></aqua>",
                    "<gray>Buka pratinjau HMCCosmetics 360° in-game.</gray>"));
        }
        if (returnToAdminHub) {
            inventory.setItem(50, createSimpleBtn(Material.OAK_DOOR, "<gray><bold>Kembali ke Admin Hub</bold></gray>", "<gray>Kembali ke panel utama /ac.</gray>"));
        } else {
            inventory.setItem(50, createSimpleBtn(Material.OAK_DOOR, "<red><bold>Tutup Menu</bold></red>", "<gray>Kembali ke permainan.</gray>"));
        }
    }

    private ItemStack buildItemIconForViewer(CosmeticItem item) {
        if (!bedrockViewer) {
            ItemStack stack = new ItemStack(item.getIcon() != null ? item.getIcon() : Material.PAPER);
            ItemMeta meta = stack.getItemMeta();
            if (meta != null && item.getCustomModelData() > 0) {
                meta.setCustomModelData(item.getCustomModelData());
                stack.setItemMeta(meta);
            }
            return stack;
        }
        return createBedrockFallbackIcon(item);
    }

    /**
     * Expressive vanilla fallback icons for Bedrock/Geyser players so /cosmetics NEVER shows blank sheets of paper.
     */
    public static Material resolveBedrockFallbackMaterial(CosmeticItem item) {
        String id = item.getId().toLowerCase(Locale.ROOT);
        if (item.getType() == CosmeticType.ARMOR_SKIN) {
            return Material.LEATHER_CHESTPLATE;
        }
        return switch (item.getType()) {
            case WINGS -> (id.startsWith("cape_") || id.contains("banner")) ? Material.RED_BANNER : Material.ELYTRA;
            case HEAD -> id.contains("crown") || id.contains("diadem") || id.contains("halo")
                    ? Material.GOLDEN_HELMET
                    : (id.contains("mask") || id.contains("flower") ? Material.CHERRY_SAPLING : Material.DIAMOND_HELMET);
            case AURA -> {
                if (id.contains("solar") || id.contains("flame")) yield Material.BLAZE_POWDER;
                if (id.contains("tempest") || id.contains("lightning") || id.contains("celestial")) yield Material.LIGHTNING_ROD;
                if (id.contains("verdant") || id.contains("blossom")) yield Material.EMERALD;
                if (id.contains("ocean") || id.contains("bubble")) yield Material.HEART_OF_THE_SEA;
                if (id.contains("frost")) yield Material.BLUE_ICE;
                if (id.contains("midas")) yield Material.GOLD_INGOT;
                yield Material.ENDER_EYE;
            }
            case TRAIL -> {
                if (id.contains("flame")) yield Material.FIRE_CHARGE;
                if (id.contains("cherry")) yield Material.CHERRY_LEAVES;
                if (id.contains("rune")) yield Material.ENCHANTING_TABLE;
                if (id.contains("spark")) yield Material.LIGHTNING_ROD;
                yield Material.GOLD_BLOCK;
            }
            case KILL_EFFECT -> {
                if (id.contains("lightning")) yield Material.TRIDENT;
                if (id.contains("confetti")) yield Material.FIREWORK_ROCKET;
                if (id.contains("blood")) yield Material.REDSTONE;
                yield Material.WITHER_SKELETON_SKULL;
            }
            default -> Material.NETHER_STAR;
        };
    }

    public static ItemStack createBedrockFallbackIcon(CosmeticItem item) {
        Material mat = resolveBedrockFallbackMaterial(item);
        ItemStack stack = new ItemStack(mat);
        if (item.getType() == CosmeticType.ARMOR_SKIN && stack.getItemMeta() instanceof LeatherArmorMeta lam) {
            String id = item.getId().toLowerCase(Locale.ROOT);
            Color col = switch (id) {
                case "armor_envy_knight" -> Color.fromRGB(16, 185, 129);
                case "armor_vel_crimson" -> Color.fromRGB(220, 38, 38);
                case "armor_sloth_evo" -> Color.fromRGB(147, 51, 234);
                case "armor_the_earth" -> Color.fromRGB(44, 154, 78);
                default -> Color.fromRGB(100, 116, 139);
            };
            lam.setColor(col);
            stack.setItemMeta(lam);
        }
        return stack;
    }

    private ItemStack createLoadoutSummaryHead() {
        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        if (head.getItemMeta() instanceof SkullMeta sm) {
            sm.setPlayerProfile(player.getPlayerProfile());
            sm.displayName(mm.deserialize("<!i><#38bdf8><bold>✦ Kosmetik Aktif Kamu</bold></#38bdf8>"));
            CosmeticsManager cm = plugin.getCosmeticsManager();
            UUID uuid = player.getUniqueId();
            List<Component> lore = new ArrayList<>();
            lore.add(formatLoadoutLine("Sayap & Jubah", cm.getActiveCosmeticItem(uuid, CosmeticType.WINGS)));
            lore.add(formatLoadoutLine("Mahkota & Kepala", cm.getActiveCosmeticItem(uuid, CosmeticType.HEAD)));
            lore.add(formatLoadoutLine("Skin Armor", cm.getActiveCosmeticItem(uuid, CosmeticType.ARMOR_SKIN)));
            lore.add(formatLoadoutLine("Aura Tubuh", cm.getActiveCosmeticItem(uuid, CosmeticType.AURA)));
            lore.add(formatLoadoutLine("Jejak Kaki", cm.getActiveCosmeticItem(uuid, CosmeticType.TRAIL)));
            lore.add(formatLoadoutLine("Efek Kill", cm.getActiveCosmeticItem(uuid, CosmeticType.KILL_EFFECT)));
            lore.add(Component.empty());
            lore.add(mm.deserialize("<!i><gray>• Tekan <white>Shift di udara</white> untuk Wing Dash!</gray>"));
            lore.add(mm.deserialize("<!i><red>• Shift + Klik untuk melepas semua kosmetik.</red>"));
            sm.lore(lore);
            head.setItemMeta(sm);
        }
        return head;
    }

    private Component formatLoadoutLine(String label, CosmeticItem active) {
        String val = (active != null) ? active.getDisplayName() : "<dark_gray>Tidak aktif</dark_gray>";
        return mm.deserialize("<!i><gray>• " + label + ":</gray> " + val);
    }

    private ItemStack createTabItem(Material javaMat, int javaCmd, Material bedrockMat, String name, boolean selected) {
        ItemStack item = new ItemStack(bedrockViewer ? bedrockMat : javaMat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            if (!bedrockViewer && javaCmd > 0) meta.setCustomModelData(javaCmd);
            if (selected) meta.setEnchantmentGlintOverride(true);
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
            meta.displayName(mm.deserialize("<!i>" + name));
            meta.lore(List.of(mm.deserialize(selected ? "<!i><green><bold>✦ Tab Aktif</bold></green>" : "<!i><gray>Klik untuk membuka kategori ini.</gray>")));
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack createSimpleBtn(Material mat, String title, String subtitle) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(mm.deserialize("<!i>" + title));
            meta.lore(List.of(mm.deserialize("<!i>" + subtitle)));
            item.setItemMeta(meta);
        }
        return item;
    }

    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        int slot = event.getRawSlot();

        if (slot == 4) {
            if (event.isShiftClick()) {
                for (CosmeticType t : CosmeticType.values()) {
                    plugin.getCosmeticsManager().clearCosmetic(player, t);
                }
                player.sendMessage(mm.deserialize("<#f5c542>Kosmetik</#f5c542> <dark_gray>·</dark_gray> <yellow>Seluruh kosmetik aktif telah dilepas.</yellow>"));
                player.playSound(player.getLocation(), Sound.BLOCK_FIRE_EXTINGUISH, 0.8f, 1.15f);
                buildGUI();
            }
            return;
        }

        if (slot == 50) {
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.0f);
            if (returnToAdminHub && player.hasPermission(com.apexsions.core.api.Permissions.ADMIN)) {
                new com.apexsions.core.gui.admin.MasterAdminGUI(plugin, player).open();
            } else {
                player.closeInventory();
            }
            return;
        }
        if (slot == 46 && page > 0) {
            page--;
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.15f);
            buildGUI();
            return;
        }
        if (slot == 47) {
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.25f);
            new CosmeticSetWardrobeGUI(plugin, player, returnToAdminHub).open();
            return;
        }
        if (slot == 52) {
            page++;
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.15f);
            buildGUI();
            return;
        }

        CosmeticType clickedTab = switch (slot) {
            case 1 -> CosmeticType.WINGS;
            case 2 -> CosmeticType.HEAD;
            case 3 -> CosmeticType.ARMOR_SKIN;
            case 5 -> CosmeticType.AURA;
            case 6 -> CosmeticType.TRAIL;
            case 7 -> CosmeticType.KILL_EFFECT;
            default -> null;
        };
        if (clickedTab != null) {
            activeTab = clickedTab;
            page = 0;
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
            buildGUI();
            return;
        }

        if (slot == 49 && !bedrockViewer && plugin.getCosmeticDisplayManager() != null && plugin.getCosmeticDisplayManager().isHmcActive()) {
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.25f);
            plugin.getCosmeticDisplayManager().getHmcBridge().openWardrobe(player);
            return;
        }
        if (slot == 48) {
            plugin.getCosmeticsManager().clearCosmetic(player, activeTab);
            player.sendMessage(mm.deserialize("<#f5c542>Kosmetik</#f5c542> <dark_gray>·</dark_gray> <yellow>Kosmetik pada kategori ini telah dilepas.</yellow>"));
            player.playSound(player.getLocation(), Sound.BLOCK_FIRE_EXTINGUISH, 0.8f, 1.2f);
            buildGUI();
            return;
        }

        if (slotItemMap.containsKey(slot)) {
            CosmeticItem item = slotItemMap.get(slot);
            if (!plugin.getCosmeticsManager().isCosmeticUnlocked(player, item)) {
                player.sendMessage(mm.deserialize("<#f5c542>Kosmetik</#f5c542> <dark_gray>·</dark_gray> <red>Kosmetik ini masih terkunci.</red>"));
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.8f, 1.0f);
                return;
            }

            String currentId = plugin.getCosmeticsManager().getActiveCosmeticId(player.getUniqueId(), activeTab);
            if (currentId != null && currentId.equalsIgnoreCase(item.getId())) {
                plugin.getCosmeticsManager().clearCosmetic(player, activeTab);
                player.sendMessage(mm.deserialize("<#f5c542>Kosmetik</#f5c542> <dark_gray>·</dark_gray> <yellow>Kosmetik dilepas.</yellow>"));
                player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.8f, 1.2f);
            } else {
                plugin.getCosmeticsManager().setCosmetic(player, item);
                player.sendMessage(mm.deserialize("<#f5c542>Kosmetik</#f5c542> <dark_gray>·</dark_gray> <green>Kosmetik </green>" + item.getDisplayName() + "<green> aktif!</green>"));
                player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.8f, 1.4f);
            }
            buildGUI();
        }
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
