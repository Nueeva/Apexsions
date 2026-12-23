package com.apexsions.core.cosmetics.gui;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.cosmetics.CosmeticItem;
import com.apexsions.core.cosmetics.CosmeticSetPreset;
import com.apexsions.core.cosmetics.CosmeticsManager;
import com.apexsions.core.resourcepack.ResourcePackTracker;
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
 * Full-Set Wardrobe Presets GUI (1-click equip matching Wings + Head + Armor Skin + Aura + Trail).
 * Syncs cleanly through CosmeticsManager (including HMCCosmeticsBridge when active).
 */
public class CosmeticSetWardrobeGUI implements InventoryHolder {

    private static final int[] PRESET_SLOTS = new int[]{
            11, 12, 13, 14, 15,
            20, 21, 22, 23, 24
    };

    private final ApexsionsCorePlugin plugin;
    private final Player player;
    private final boolean returnToAdminHub;
    private final boolean bedrockViewer;
    private final boolean viewerHasPack;
    private final Inventory inventory;
    private final MiniMessage mm = MiniMessage.miniMessage();
    private final Map<Integer, CosmeticSetPreset> slotPresetMap = new HashMap<>();

    public CosmeticSetWardrobeGUI(ApexsionsCorePlugin plugin, Player player, boolean returnToAdminHub) {
        this.plugin = plugin;
        this.player = player;
        this.returnToAdminHub = returnToAdminHub;
        this.bedrockViewer = ResourcePackTracker.isBedrockPlayer(player.getUniqueId());
        this.viewerHasPack = !this.bedrockViewer && plugin.getApi() != null && plugin.getApi().hasCustomResourcePack(player.getUniqueId());
        Component title = com.apexsions.core.ui.UiHudGlyphs.buildPaintedMenuTitle(
                "cosmetics",
                "<#f5c542><bold>Koleksi Set Kosmetik</bold></#f5c542>",
                viewerHasPack
        );
        this.inventory = Bukkit.createInventory(this, 36, title);
        buildGUI();
    }

    public void open() {
        buildGUI();
        player.openInventory(inventory);
    }

    public void buildGUI() {
        inventory.clear();
        slotPresetMap.clear();

        ItemStack border = com.apexsions.core.ui.UiHudGlyphs.createMenuFiller(viewerHasPack, Material.BLACK_STAINED_GLASS_PANE);
        for (int i = 0; i < 36; i++) {
            if (i < 9 || i >= 27 || i % 9 == 0 || i % 9 == 8) {
                inventory.setItem(i, border);
            }
        }

        CosmeticsManager cm = plugin.getCosmeticsManager();
        List<CosmeticSetPreset> presets = CosmeticSetPreset.getAllPresets();
        for (int i = 0; i < presets.size() && i < PRESET_SLOTS.length; i++) {
            int slot = PRESET_SLOTS[i];
            CosmeticSetPreset preset = presets.get(i);
            slotPresetMap.put(slot, preset);

            ItemStack icon = new ItemStack(bedrockViewer ? preset.bedrockIcon() : Material.PAPER);
            ItemMeta meta = icon.getItemMeta();
            if (meta != null) {
                if (!bedrockViewer && preset.javaIconCmd() > 0) {
                    meta.setCustomModelData(preset.javaIconCmd());
                }
                meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS);
                meta.displayName(mm.deserialize("<!i>" + preset.displayName()));

                List<Component> lore = new ArrayList<>();
                lore.add(mm.deserialize("<!i><gray>" + preset.subtitle() + "</gray>"));
                lore.add(Component.empty());

                int unlockedCount = 0;
                List<String> ids = preset.allPieceIds();
                for (String pieceId : ids) {
                    CosmeticItem ci = cm.getCosmetic(pieceId).orElse(null);
                    if (ci == null) continue;
                    boolean unlocked = cm.isCosmeticUnlocked(player, ci);
                    if (unlocked) unlockedCount++;
                    String status = unlocked ? "<green>✔</green>" : "<red>✖</red>";
                    lore.add(mm.deserialize("<!i>" + status + " " + ci.getDisplayName()));
                }
                lore.add(Component.empty());
                lore.add(mm.deserialize("<!i><gray>Koleksi:</gray> <white>" + unlockedCount + " / " + ids.size() + " bagian</white>"));
                if (unlockedCount > 0) {
                    lore.add(mm.deserialize("<!i><yellow>Klik untuk memakai semua bagian yang terbuka!</yellow>"));
                } else {
                    lore.add(mm.deserialize("<!i><red>Belum ada bagian yang terbuka dari set ini.</red>"));
                }
                meta.lore(lore);
                if (unlockedCount == ids.size() && unlockedCount > 0) {
                    meta.setEnchantmentGlintOverride(true);
                }
                icon.setItemMeta(meta);
            }
            inventory.setItem(slot, icon);
        }

        ItemStack back = new ItemStack(Material.OAK_DOOR);
        ItemMeta bMeta = back.getItemMeta();
        if (bMeta != null) {
            bMeta.displayName(mm.deserialize("<!i><yellow><bold>Kembali ke Lemari Kosmetik</bold></yellow>"));
            bMeta.lore(List.of(mm.deserialize("<!i><gray>Kembali ke daftar satuan.</gray>")));
            back.setItemMeta(bMeta);
        }
        inventory.setItem(31, back);
    }

    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        int slot = event.getRawSlot();
        if (slot == 31) {
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.0f);
            new CosmeticsMainGUI(plugin, player, returnToAdminHub).open();
            return;
        }
        CosmeticSetPreset preset = slotPresetMap.get(slot);
        if (preset == null) return;

        CosmeticsManager cm = plugin.getCosmeticsManager();
        int equipped = 0;
        List<String> lockedNames = new ArrayList<>();

        for (String pieceId : preset.allPieceIds()) {
            CosmeticItem item = cm.getCosmetic(pieceId).orElse(null);
            if (item == null) continue;
            if (cm.isCosmeticUnlocked(player, item)) {
                cm.setCosmetic(player, item);
                equipped++;
            } else {
                lockedNames.add(item.getId());
            }
        }

        if (equipped == 0) {
            player.sendMessage(mm.deserialize("<#f5c542>Kosmetik</#f5c542> <dark_gray>·</dark_gray> <red>Belum ada bagian terbuka di set ini.</red>"));
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.8f, 1.0f);
            return;
        }

        if (lockedNames.isEmpty()) {
            player.sendMessage(mm.deserialize("<#f5c542>Kosmetik</#f5c542> <dark_gray>·</dark_gray> <green>Set penuh </green>" + preset.displayName() + " <green>aktif! (" + equipped + " bagian)</green>"));
            player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.85f, 1.3f);
        } else {
            player.sendMessage(mm.deserialize("<#f5c542>Kosmetik</#f5c542> <dark_gray>·</dark_gray> <yellow>Memasang " + equipped + " bagian dari </yellow>" + preset.displayName() + " <gray>(" + lockedNames.size() + " bagian masih terkunci).</gray>"));
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_CHIME, 0.8f, 1.25f);
        }
        buildGUI();
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}
