package com.apexsions.core.weapons.gui;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.api.Permissions;
import com.apexsions.core.gui.admin.MasterAdminGUI;
import com.apexsions.core.resourcepack.ResourcePackTracker;
import com.apexsions.core.util.PlayerResolver;
import com.apexsions.core.weapons.LegendaryWeaponDef;
import com.apexsions.core.weapons.LegendaryWeaponManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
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
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 54-Slot Paginated 3D Weapon Armory & Admin Catalog GUI (/weapon, /weapon gui, /ac -> Senjata 3D).
 *
 * - Admins (Permissions.ADMIN):
 *   Left-Click  -> Give weapon directly to self
 *   Right-Click -> Prompt target online player name in chat and give weapon
 *   Shift-Click -> Give evolved Stage 2 variant directly (if evolvable)
 * - Regular players:
 *   Read-only 3D Codex (inspect models, skills, elements, evolution gates; cannot claim items).
 */
public class WeaponArmoryGUI implements InventoryHolder {

    public static final int[] DISPLAY_SLOTS = new int[]{
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34,
            37, 38, 39, 40, 41, 42, 43
    };

    public static final int ITEMS_PER_PAGE = DISPLAY_SLOTS.length; // 28 items/page -> 51 items fit in 2 pages

    public enum WeaponCategory {
        ALL("Semua Seri", "<#f5c542><bold>Semua Senjata</bold></#f5c542>", Material.NETHER_STAR, 0, Material.NETHER_STAR),
        KINGDOM("Kerajaan V5", "<aqua><bold>Seri Kerajaan V5</bold></aqua>", Material.NETHERITE_SWORD, 5001, Material.DIAMOND_SWORD),
        BRUTAL("Brutal Legends", "<red><bold>Brutal Legends</bold></red>", Material.NETHERITE_SWORD, 5021, Material.BLAZE_POWDER),
        GALAXY("Galaxy Set", "<light_purple><bold>Galaxy Set</bold></light_purple>", Material.NETHERITE_SWORD, 5041, Material.AMETHYST_SHARD),
        EARTH("The Earth Set", "<green><bold>The Earth Set</bold></green>", Material.NETHERITE_SWORD, 5061, Material.EMERALD),
        CURATED("Japanese & Core", "<gold><bold>Japanese & Core</bold></gold>", Material.NETHERITE_SWORD, 5081, Material.FIRE_CHARGE);

        private final String label;
        private final String tabTitle;
        private final Material javaMaterial;
        private final int javaCmd;
        private final Material bedrockMaterial;

        WeaponCategory(String label, String tabTitle, Material javaMaterial, int javaCmd, Material bedrockMaterial) {
            this.label = label;
            this.tabTitle = tabTitle;
            this.javaMaterial = javaMaterial;
            this.javaCmd = javaCmd;
            this.bedrockMaterial = bedrockMaterial;
        }

        public String getLabel() {
            return label;
        }

        public String getTabTitle() {
            return tabTitle;
        }

        public Material getJavaMaterial() {
            return javaMaterial;
        }

        public int getJavaCmd() {
            return javaCmd;
        }

        public Material getBedrockMaterial() {
            return bedrockMaterial;
        }
    }

    private final ApexsionsCorePlugin plugin;
    private final Player player;
    private final boolean returnToAdminHub;
    private final boolean bedrockViewer;
    private final Inventory inventory;
    private final MiniMessage mm = MiniMessage.miniMessage();

    private WeaponCategory activeCategory = WeaponCategory.ALL;
    private int page = 0;
    private final Map<Integer, LegendaryWeaponDef> slotWeaponMap = new HashMap<>();

    public WeaponArmoryGUI(ApexsionsCorePlugin plugin, Player player) {
        this(plugin, player, false);
    }

    public WeaponArmoryGUI(ApexsionsCorePlugin plugin, Player player, boolean returnToAdminHub) {
        this.plugin = plugin;
        this.player = player;
        this.returnToAdminHub = returnToAdminHub;
        this.bedrockViewer = ResourcePackTracker.isBedrockPlayer(player.getUniqueId());
        String title = isAdminViewer()
                ? "<#f5c542><bold>Armory Senjata</bold></#f5c542>"
                : "<#f5c542><bold>Katalog Senjata</bold></#f5c542>";
        this.inventory = Bukkit.createInventory(this, 54, mm.deserialize(title));
        buildGUI();
    }

    public void open() {
        buildGUI();
        player.openInventory(inventory);
    }

    private boolean isAdminViewer() {
        return canAdminClaim(player.hasPermission(Permissions.ADMIN));
    }

    // --- Pure Testable Helpers ---

    public static boolean canAdminClaim(boolean hasAdminPermission) {
        return hasAdminPermission;
    }

    public static WeaponCategory classifyCategory(LegendaryWeaponDef def) {
        if (def == null) return WeaponCategory.CURATED;
        String id = def.id() != null ? def.id().toLowerCase(Locale.ROOT) : "";
        int cmd = def.customModelData();

        if (id.startsWith("galaxy_") || (cmd >= 5041 && cmd <= 5054) || cmd == 5076) {
            return WeaponCategory.GALAXY;
        }
        if (id.startsWith("earth_") || (cmd >= 5061 && cmd <= 5075)) {
            return WeaponCategory.EARTH;
        }
        if (cmd >= 5001 && cmd <= 5019) {
            return WeaponCategory.KINGDOM;
        }
        if ((cmd >= 5021 && cmd <= 5039) || (cmd >= 5087 && cmd <= 5099)) {
            return WeaponCategory.BRUTAL;
        }
        return WeaponCategory.CURATED;
    }

    public static List<LegendaryWeaponDef> filterWeapons(Collection<LegendaryWeaponDef> all, WeaponCategory category) {
        if (all == null || all.isEmpty()) return Collections.emptyList();
        if (category == null || category == WeaponCategory.ALL) {
            return new ArrayList<>(all);
        }
        List<LegendaryWeaponDef> out = new ArrayList<>();
        for (LegendaryWeaponDef def : all) {
            if (classifyCategory(def) == category) {
                out.add(def);
            }
        }
        return out;
    }

    public static int computeTotalPages(int totalItems, int pageSize) {
        if (pageSize <= 0) return 1;
        return Math.max(1, (int) Math.ceil(Math.max(0, totalItems) / (double) pageSize));
    }

    public static List<LegendaryWeaponDef> slicePage(List<LegendaryWeaponDef> items, int page, int pageSize) {
        if (items == null || items.isEmpty() || pageSize <= 0) return Collections.emptyList();
        int totalPages = computeTotalPages(items.size(), pageSize);
        int clampedPage = Math.max(0, Math.min(page, totalPages - 1));
        int start = clampedPage * pageSize;
        int end = Math.min(items.size(), start + pageSize);
        return items.subList(start, end);
    }

    public static String resolveTargetWeaponId(LegendaryWeaponDef def, boolean shiftClick) {
        if (def == null) return null;
        if (shiftClick && def.canEvolve()) {
            return def.evolvesToId();
        }
        return def.id();
    }

    // --- Rendering ---

    public void buildGUI() {
        inventory.clear();
        slotWeaponMap.clear();

        ItemStack border = createGlass(Material.BLACK_STAINED_GLASS_PANE, "<dark_gray> </dark_gray>");
        ItemStack footerAccent = createGlass(Material.GRAY_STAINED_GLASS_PANE, "<dark_gray> </dark_gray>");

        for (int i = 0; i < 54; i++) {
            if (i < 9 || i >= 45 || i % 9 == 0 || i % 9 == 8) {
                inventory.setItem(i, border);
            }
        }
        inventory.setItem(47, footerAccent);
        inventory.setItem(51, footerAccent);

        LegendaryWeaponManager wm = plugin.getLegendaryWeaponManager();
        Collection<LegendaryWeaponDef> allWeapons = wm != null ? wm.getAllWeapons() : Collections.emptyList();
        boolean admin = isAdminViewer();

        // Top Row Category Tabs (1, 2, 3, 5, 6, 7) + Center Info (4)
        inventory.setItem(1, createCategoryTab(WeaponCategory.ALL, allWeapons.size()));
        inventory.setItem(2, createCategoryTab(WeaponCategory.KINGDOM, filterWeapons(allWeapons, WeaponCategory.KINGDOM).size()));
        inventory.setItem(3, createCategoryTab(WeaponCategory.BRUTAL, filterWeapons(allWeapons, WeaponCategory.BRUTAL).size()));
        inventory.setItem(5, createCategoryTab(WeaponCategory.GALAXY, filterWeapons(allWeapons, WeaponCategory.GALAXY).size()));
        inventory.setItem(6, createCategoryTab(WeaponCategory.EARTH, filterWeapons(allWeapons, WeaponCategory.EARTH).size()));
        inventory.setItem(7, createCategoryTab(WeaponCategory.CURATED, filterWeapons(allWeapons, WeaponCategory.CURATED).size()));

        List<LegendaryWeaponDef> filtered = filterWeapons(allWeapons, activeCategory);
        int totalPages = computeTotalPages(filtered.size(), ITEMS_PER_PAGE);
        page = Math.max(0, Math.min(page, totalPages - 1));

        inventory.setItem(4, createCenterInfoItem(wm, allWeapons.size(), filtered.size(), totalPages, admin));

        List<LegendaryWeaponDef> visible = slicePage(filtered, page, ITEMS_PER_PAGE);
        for (int i = 0; i < visible.size() && i < DISPLAY_SLOTS.length; i++) {
            int slot = DISPLAY_SLOTS[i];
            LegendaryWeaponDef def = visible.get(i);
            slotWeaponMap.put(slot, def);
            inventory.setItem(slot, createWeaponDisplayItem(def, admin));
        }

        // Pagination
        if (page > 0) {
            inventory.setItem(46, createSimpleBtn(Material.ARROW,
                    "<yellow><bold>Halaman Sebelumnya</bold></yellow>",
                    List.of("<gray>Buka halaman " + page + " dari " + totalPages + "</gray>")));
        }
        if (page + 1 < totalPages) {
            inventory.setItem(52, createSimpleBtn(Material.ARROW,
                    "<yellow><bold>Halaman Berikutnya</bold></yellow>",
                    List.of("<gray>Buka halaman " + (page + 2) + " dari " + totalPages + "</gray>")));
        }

        // Bottom Controls (48, 49, 50)
        inventory.setItem(48, createEvolveButton(wm, admin));

        if (returnToAdminHub) {
            inventory.setItem(49, createSimpleBtn(Material.OAK_DOOR,
                    "<gray><bold>Kembali ke Admin Hub</bold></gray>",
                    List.of("<gray>Kembali ke panel utama /ac.</gray>")));
            inventory.setItem(50, createSimpleBtn(Material.BARRIER,
                    "<red><bold>Tutup</bold></red>",
                    List.of("<gray>Keluar dari Armory Senjata.</gray>")));
        } else {
            inventory.setItem(49, createSimpleBtn(Material.BARRIER,
                    "<red><bold>Tutup Menu</bold></red>",
                    List.of("<gray>Kembali ke permainan.</gray>")));
            if (admin) {
                inventory.setItem(50, createSimpleBtn(Material.NETHER_STAR,
                        "<#f5c542><bold>Buka Admin Hub (/ac)</bold></#f5c542>",
                        List.of("<gray>Loncat cepat ke panel utama admin.</gray>")));
            }
        }
    }

    private ItemStack createCategoryTab(WeaponCategory cat, int count) {
        boolean selected = (activeCategory == cat);
        ItemStack stack = new ItemStack(bedrockViewer ? cat.getBedrockMaterial() : cat.getJavaMaterial());
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            if (!bedrockViewer && cat.getJavaCmd() > 0) {
                meta.setCustomModelData(cat.getJavaCmd());
            }
            if (selected) {
                meta.setEnchantmentGlintOverride(true);
            }
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_UNBREAKABLE, ItemFlag.HIDE_ENCHANTS);
            meta.displayName(mm.deserialize("<!i>" + cat.getTabTitle() + " <gray>(" + count + ")</gray>"));
            meta.lore(List.of(mm.deserialize(selected
                    ? "<!i><green><bold>✦ Kategori Aktif</bold></green>"
                    : "<!i><gray>Klik untuk menyaring seri ini.</gray>")));
            stack.setItemMeta(meta);
        }
        return stack;
    }

    private ItemStack createCenterInfoItem(LegendaryWeaponManager wm, int totalAll, int filteredCount, int totalPages, boolean admin) {
        ItemStack stack = new ItemStack(Material.BOOK);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.displayName(mm.deserialize("<!i><#f5c542><bold>Armory Senjata</bold></#f5c542>"));
            List<Component> lore = new ArrayList<>();
            lore.add(mm.deserialize("<!i><gray>Kategori:</gray> <white>" + activeCategory.getLabel() + "</white> <dark_gray>(" + filteredCount + "/" + totalAll + ")</dark_gray>"));
            lore.add(mm.deserialize("<!i><gray>Halaman:</gray> <aqua>" + (page + 1) + " / " + totalPages + "</aqua>"));

            if (wm != null) {
                ItemStack hand = player.getInventory().getItemInMainHand();
                LegendaryWeaponDef held = wm.identifyWeaponForVisualCombat(hand).orElse(null);
                if (held != null) {
                    int kills = wm.getWeaponKills(hand);
                    lore.add(Component.empty());
                    lore.add(mm.deserialize("<!i><gray>Di Tangan:</gray> " + held.displayName()));
                    lore.add(mm.deserialize("<!i><gray>Stage " + held.stage() + " · Kill:</gray> <white>" + kills + "</white>"));
                }
            }

            lore.add(Component.empty());
            if (admin) {
                lore.add(mm.deserialize("<!i><green>Klik Kiri</green> <dark_gray>·</dark_gray> <white>Ambil ke inventori</white>"));
                lore.add(mm.deserialize("<!i><aqua>Klik Kanan</aqua> <dark_gray>·</dark_gray> <white>Berikan ke pemain</white>"));
                lore.add(mm.deserialize("<!i><light_purple>Shift + Klik</light_purple> <dark_gray>·</dark_gray> <white>Ambil versi Evolusi</white>"));
            } else {
                lore.add(mm.deserialize("<!i><gray>Mode Katalog (Baca-Saja).</gray>"));
                lore.add(mm.deserialize("<!i><gray>Pegang senjata & ketik <white>/weapon info</white>.</gray>"));
            }
            meta.lore(lore);
            stack.setItemMeta(meta);
        }
        return stack;
    }

    private ItemStack createEvolveButton(LegendaryWeaponManager wm, boolean admin) {
        ItemStack stack = new ItemStack(Material.ANVIL);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.displayName(mm.deserialize("<!i><light_purple><bold>Evolusi Senjata Di Tangan</bold></light_purple>"));
            List<Component> lore = new ArrayList<>();
            LegendaryWeaponDef held = wm != null ? wm.identifyWeapon(player.getInventory().getItemInMainHand()).orElse(null) : null;
            if (held == null) {
                lore.add(mm.deserialize("<!i><gray>Pegang senjata Stage 1 di tangan utama.</gray>"));
            } else if (!held.canEvolve()) {
                lore.add(mm.deserialize("<!i><gray>Di Tangan:</gray> " + held.displayName()));
                lore.add(mm.deserialize("<!i><yellow>Sudah mencapai tahap tertinggi.</yellow>"));
            } else {
                int kills = wm.getWeaponKills(player.getInventory().getItemInMainHand());
                lore.add(mm.deserialize("<!i><gray>Di Tangan:</gray> " + held.displayName()));
                lore.add(mm.deserialize("<!i><gray>Syarat:</gray> <white>Lv." + held.requiredEvoLevel() + " & " + kills + "/" + held.requiredEvoKills() + " Kill</white>"));
            }
            lore.add(Component.empty());
            if (admin) {
                lore.add(mm.deserialize("<!i><light_purple>Klik Kiri</light_purple> <dark_gray>·</dark_gray> <white>Paksa Evolusi (Admin)</white>"));
                lore.add(mm.deserialize("<!i><yellow>Klik Kanan</yellow> <dark_gray>·</dark_gray> <white>Evolusi Normal</white>"));
            } else {
                lore.add(mm.deserialize("<!i><yellow>Klik untuk mengevolusi senjata di tangan.</yellow>"));
            }
            meta.lore(lore);
            stack.setItemMeta(meta);
        }
        return stack;
    }

    private ItemStack createWeaponDisplayItem(LegendaryWeaponDef def, boolean admin) {
        ItemStack stack = new ItemStack(def.material());
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.displayName(mm.deserialize("<!i>" + def.displayName()));
            if (!bedrockViewer && def.customModelData() > 0) {
                meta.setCustomModelData(def.customModelData());
            }
            meta.setUnbreakable(true);
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_UNBREAKABLE, ItemFlag.HIDE_ENCHANTS);

            WeaponCategory cat = classifyCategory(def);
            List<Component> lore = new ArrayList<>();
            lore.add(mm.deserialize("<!i><gray>" + def.loreSubtitle() + "</gray>"));
            lore.add(Component.empty());
            lore.add(mm.deserialize("<!i><#f5c542>Seri:</#f5c542> <white>" + cat.getLabel() + "</white> <dark_gray>·</dark_gray> <#f5c542>ID:</#f5c542> <gray>" + def.id() + "</gray>"));
            lore.add(mm.deserialize("<!i><#f5c542>Elemen:</#f5c542> <white>" + def.element().name() + "</white> <dark_gray>·</dark_gray> <#f5c542>Tahap:</#f5c542> <aqua>Stage " + def.stage() + "</aqua>"));
            if (def.bonusDamage() > 0) {
                lore.add(mm.deserialize("<!i><#f5c542>Bonus Serangan:</#f5c542> <red>+" + String.format(Locale.US, "%.1f", def.bonusDamage()) + " DMG</red>"));
            } else {
                lore.add(mm.deserialize("<!i><#f5c542>Tipe:</#f5c542> <gray>Tool / Perisai Non-P2W</gray>"));
            }
            lore.add(mm.deserialize("<!i><yellow>Skill 1:</yellow> <white>" + def.skill1Name() + "</white> <gray>(" + def.skill1CooldownSec() + " dtk)</gray>"));
            if (def.hasUltimateUnlocked()) {
                lore.add(mm.deserialize("<!i><gold>Ultimate:</gold> <white>" + def.skill2Name() + "</white> <gray>(" + def.skill2CooldownSec() + " dtk)</gray>"));
            } else if (def.canEvolve()) {
                lore.add(mm.deserialize("<!i><light_purple>Evolusi:</light_purple> <white>Lv." + def.requiredEvoLevel() + " & " + def.requiredEvoKills() + " Kill</white>"));
            }

            lore.add(Component.empty());
            if (admin) {
                lore.add(mm.deserialize("<!i><green>Klik Kiri</green> <dark_gray>·</dark_gray> <white>Ambil ke inventori</white>"));
                lore.add(mm.deserialize("<!i><aqua>Klik Kanan</aqua> <dark_gray>·</dark_gray> <white>Berikan ke pemain lain</white>"));
                if (def.canEvolve()) {
                    lore.add(mm.deserialize("<!i><light_purple>Shift + Klik</light_purple> <dark_gray>·</dark_gray> <white>Ambil versi Evolusi</white>"));
                }
            } else {
                lore.add(mm.deserialize("<!i><gray>Mode Katalog · Dapatkan dari Boss, Crate, atau Event.</gray>"));
            }

            meta.lore(lore);
            stack.setItemMeta(meta);
        }
        return stack;
    }

    // --- Click Handling ---

    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        int slot = event.getRawSlot();
        if (slot < 0 || slot >= 54) {
            return;
        }

        // Category Tabs
        WeaponCategory clickedTab = switch (slot) {
            case 1 -> WeaponCategory.ALL;
            case 2 -> WeaponCategory.KINGDOM;
            case 3 -> WeaponCategory.BRUTAL;
            case 5 -> WeaponCategory.GALAXY;
            case 6 -> WeaponCategory.EARTH;
            case 7 -> WeaponCategory.CURATED;
            default -> null;
        };
        if (clickedTab != null) {
            activeCategory = clickedTab;
            page = 0;
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
            buildGUI();
            return;
        }

        // Pagination
        if (slot == 46 && page > 0) {
            page--;
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.15f);
            buildGUI();
            return;
        }
        if (slot == 52) {
            LegendaryWeaponManager wm = plugin.getLegendaryWeaponManager();
            int total = wm != null ? filterWeapons(wm.getAllWeapons(), activeCategory).size() : 0;
            int totalPages = computeTotalPages(total, ITEMS_PER_PAGE);
            if (page + 1 < totalPages) {
                page++;
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.15f);
                buildGUI();
            }
            return;
        }

        // Evolve held weapon
        if (slot == 48) {
            LegendaryWeaponManager wm = plugin.getLegendaryWeaponManager();
            if (wm == null) return;
            boolean force = isAdminViewer() && !event.isRightClick();
            player.closeInventory();
            wm.tryEvolveHeldWeapon(player, force);
            return;
        }

        // Footer navigation
        if (slot == 49) {
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.0f);
            if (returnToAdminHub && isAdminViewer()) {
                new MasterAdminGUI(plugin, player).open();
            } else {
                player.closeInventory();
            }
            return;
        }
        if (slot == 50) {
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.0f);
            if (returnToAdminHub) {
                player.closeInventory();
            } else if (isAdminViewer()) {
                new MasterAdminGUI(plugin, player).open();
            }
            return;
        }

        // Weapon Item Click
        LegendaryWeaponDef def = slotWeaponMap.get(slot);
        if (def == null) return;

        // Re-verify live admin permission on every click (security boundary)
        if (!isAdminViewer()) {
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 0.9f);
            player.sendActionBar(mm.deserialize("<gray>Mode katalog: senjata ini diperoleh lewat Boss, Crate, atau Event.</gray>"));
            return;
        }

        LegendaryWeaponManager wm = plugin.getLegendaryWeaponManager();
        if (wm == null) return;

        String targetWeaponId = resolveTargetWeaponId(def, event.isShiftClick());
        if (event.isRightClick() && !event.isShiftClick()) {
            if (plugin.getAdminChatInputManager() == null) {
                player.sendMessage(mm.deserialize("<#f5c542>Senjata</#f5c542> <dark_gray>·</dark_gray> <gray>Gunakan: <white>/weapon give <pemain> " + targetWeaponId + "</white></gray>"));
                return;
            }
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
            plugin.getAdminChatInputManager().startSession(
                    player,
                    "Ketik nama pemain online untuk menerima " + targetWeaponId + ":",
                    input -> {
                        Player target = PlayerResolver.resolveOnline(input.trim());
                        if (target == null) {
                            player.sendMessage(mm.deserialize("<#f5c542>Senjata</#f5c542> <dark_gray>·</dark_gray> <red>Pemain <white><name></white> tidak ditemukan atau sedang offline.</red>",
                                    Placeholder.unparsed("name", input.trim())));
                            open();
                            return;
                        }
                        giveWeaponStack(wm, player, target, targetWeaponId);
                        open();
                    },
                    this::open
            );
            return;
        }

        // Left-Click (or Shift-Click for evolved form): give directly to self
        giveWeaponStack(wm, player, player, targetWeaponId);
    }

    private void giveWeaponStack(LegendaryWeaponManager wm, Player admin, Player target, String weaponId) {
        ItemStack stack = wm.createBestWeaponItem(weaponId);
        if (stack == null) {
            admin.sendMessage(mm.deserialize("<#f5c542>Senjata</#f5c542> <dark_gray>·</dark_gray> <red>Gagal membuat item <white><id></white>.</red>",
                    Placeholder.unparsed("id", weaponId)));
            admin.playSound(admin.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.8f, 1.0f);
            return;
        }
        Map<Integer, ItemStack> leftover = target.getInventory().addItem(stack);
        if (!leftover.isEmpty()) {
            leftover.values().forEach(rem -> target.getWorld().dropItemNaturally(target.getLocation(), rem));
        }
        admin.playSound(admin.getLocation(), Sound.ENTITY_ITEM_PICKUP, 0.85f, 1.2f);
        if (admin.getUniqueId().equals(target.getUniqueId())) {
            admin.sendMessage(mm.deserialize("<#f5c542>Senjata</#f5c542> <dark_gray>·</dark_gray> <green>Mengambil <white><id></white> ke inventori.</green>",
                    Placeholder.unparsed("id", weaponId)));
        } else {
            admin.sendMessage(mm.deserialize("<#f5c542>Senjata</#f5c542> <dark_gray>·</dark_gray> <green>Berhasil memberikan <white><id></white> ke <white><target></white>.</green>",
                    Placeholder.unparsed("id", weaponId),
                    Placeholder.unparsed("target", target.getName())));
            target.sendMessage(mm.deserialize("<#f5c542>Senjata</#f5c542> <dark_gray>·</dark_gray> <green>Kamu menerima senjata legendaris baru!</green>"));
        }
    }

    private ItemStack createSimpleBtn(Material mat, String title, List<String> loreLines) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(mm.deserialize("<!i>" + title));
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
            List<Component> lore = new ArrayList<>();
            for (String line : loreLines) {
                lore.add(mm.deserialize("<!i>" + line));
            }
            meta.lore(lore);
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
