package com.apexsions.fishing.gui.profile;

import com.apexsions.fishing.ApexsionsFishing;
import com.apexsions.fishing.model.PlayerFishingStats;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Fishing Leaderboard GUI reading exclusively from asynchronously cached leaderboard snapshots.
 */
public class FishingLeaderboardGUI implements InventoryHolder {

    public enum LeaderboardType {
        HEAVIEST_CATCH("Tangkapan Terberat", Material.TROPICAL_FISH),
        TOTAL_WEIGHT("Total Bobot Kumulatif", Material.ANVIL),
        TOTAL_FISH("Total Ikan Tertangkap", Material.COD);

        private final String title;
        private final Material icon;

        LeaderboardType(String title, Material icon) {
            this.title = title;
            this.icon = icon;
        }

        public String getTitle() {
            return title;
        }

        public Material getIcon() {
            return icon;
        }
    }

    private final ApexsionsFishing plugin;
    private final Player player;
    private final Inventory inventory;
    private final MiniMessage mm = MiniMessage.miniMessage();
    private LeaderboardType currentType = LeaderboardType.HEAVIEST_CATCH;

    public static final int SLOT_TAB_HEAVIEST = 2;
    public static final int SLOT_TAB_WEIGHT = 4;
    public static final int SLOT_TAB_COUNT = 6;
    public static final int SLOT_BACK = 49;

    public static final int[] TOP_SLOTS = {
            19, 20, 21, 22, 23, 24, 25,
            29, 30, 31
    };

    public FishingLeaderboardGUI(@NotNull ApexsionsFishing plugin, @NotNull Player player) {
        this.plugin = plugin;
        this.player = player;
        this.inventory = Bukkit.createInventory(this, 54, mm.deserialize("<#f5c542><bold>Top Angler Apexsions</bold></#f5c542>"));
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

        ItemStack borderGlass = createGuiItem(Material.BLACK_STAINED_GLASS_PANE, " ", List.of());
        for (int i = 0; i < 54; i++) {
            if (i < 9 || i >= 45 || i % 9 == 0 || i % 9 == 8) {
                inventory.setItem(i, borderGlass);
            }
        }

        renderTabs();

        List<PlayerFishingStats> topList;
        if (currentType == LeaderboardType.HEAVIEST_CATCH) {
            topList = plugin.getVaultStorageManager().getTopHeaviestCatch(10);
        } else if (currentType == LeaderboardType.TOTAL_WEIGHT) {
            topList = plugin.getVaultStorageManager().getTopTotalWeight(10);
        } else {
            topList = plugin.getVaultStorageManager().getTopTotalFish(10);
        }

        for (int i = 0; i < TOP_SLOTS.length; i++) {
            int slot = TOP_SLOTS[i];
            int rank = i + 1;

            if (i < topList.size()) {
                PlayerFishingStats stats = topList.get(i);
                OfflinePlayer op = Bukkit.getOfflinePlayer(stats.getPlayerUuid());
                String pName = op.getName() != null ? op.getName() : "Pemancing #" + rank;

                ItemStack skull = new ItemStack(Material.PLAYER_HEAD);
                SkullMeta meta = (SkullMeta) skull.getItemMeta();
                if (meta != null) {
                    meta.setOwningPlayer(op);
                    String rankTemplate = switch (rank) {
                        case 1 -> "<gold><bold>#1 <name></bold></gold>";
                        case 2 -> "<white><bold>#2 <name></bold></white>";
                        case 3 -> "<#cd7f32><bold>#3 <name></bold></#cd7f32>";
                        default -> "<yellow><bold>#" + rank + " <name></bold></yellow>";
                    };

                    meta.displayName(mm.deserialize(rankTemplate, Placeholder.unparsed("name", pName)));
                    List<Component> lore = new ArrayList<>();
                    try {
                        if (com.apexsions.core.api.ApexsionsCoreProvider.isAvailable()) {
                            String badge = com.apexsions.core.api.ApexsionsCoreProvider.get()
                                    .formatRankBadgeForViewer(stats.getPlayerUuid(), player.getUniqueId());
                            lore.add(mm.deserialize("<gray>Rank:</gray> " + badge));
                        }
                    } catch (Throwable ignored) {}
                    lore.add(Component.empty());

                    if (currentType == LeaderboardType.HEAVIEST_CATCH) {
                        lore.add(mm.deserialize("<gray>Tangkapan terberat:</gray> <gold><bold>"
                                + String.format(Locale.US, "%.2f", stats.getHeaviestFishWeight()) + " kg</bold></gold>"));
                        lore.add(mm.deserialize("<gray>Spesies:</gray> ").append(mm.deserialize(stats.getHeaviestFishName())));
                    } else if (currentType == LeaderboardType.TOTAL_WEIGHT) {
                        lore.add(mm.deserialize("<gray>Total bobot:</gray> <gold><bold>"
                                + String.format(Locale.US, "%.2f", stats.getTotalWeightCaught()) + " kg</bold></gold>"));
                        lore.add(mm.deserialize("<gray>Total ikan:</gray> <white>" + String.format("%,d", stats.getTotalFishCaught()) + " ekor</white>"));
                    } else {
                        lore.add(mm.deserialize("<gray>Total ikan:</gray> <gold><bold>" + String.format("%,d", stats.getTotalFishCaught()) + " ekor</bold></gold>"));
                        lore.add(mm.deserialize("<gray>Total bobot:</gray> <white>"
                                + String.format(Locale.US, "%.2f", stats.getTotalWeightCaught()) + " kg</white>"));
                    }

                    meta.lore(lore);
                    skull.setItemMeta(meta);
                }
                inventory.setItem(slot, skull);
            } else {
                inventory.setItem(slot, createGuiItem(Material.LIGHT_GRAY_STAINED_GLASS_PANE,
                        "<gray>#" + rank + " - Belum ada data</gray>",
                        List.of("<dark_gray>Belum ada pemain di peringkat ini.</dark_gray>")));
            }
        }

        inventory.setItem(SLOT_BACK, createGuiItem(Material.ARROW,
                "<yellow><bold>Kembali ke Profil</bold></yellow>",
                List.of("<gray>Klik untuk kembali ke profil memancing.</gray>")));
    }

    private void renderTabs() {
        inventory.setItem(SLOT_TAB_HEAVIEST, createTabItem(LeaderboardType.HEAVIEST_CATCH));
        inventory.setItem(SLOT_TAB_WEIGHT, createTabItem(LeaderboardType.TOTAL_WEIGHT));
        inventory.setItem(SLOT_TAB_COUNT, createTabItem(LeaderboardType.TOTAL_FISH));
    }

    private ItemStack createTabItem(LeaderboardType type) {
        boolean selected = (currentType == type);
        Material mat = selected ? Material.ENCHANTED_BOOK : type.getIcon();
        String name = selected
                ? "<green><bold>" + type.getTitle() + " (Aktif)</bold></green>"
                : "<gray>" + type.getTitle() + "</gray>";

        return createGuiItem(mat, name, List.of(
                selected ? "<green>Kategori yang sedang ditampilkan.</green>" : "<yellow>Klik untuk membuka kategori ini.</yellow>"
        ));
    }

    public void handleClick(@NotNull InventoryClickEvent event) {
        event.setCancelled(true);
        int slot = event.getRawSlot();

        if (slot == SLOT_BACK) {
            new FishingProfileGUI(plugin, player).open();
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
            return;
        }

        if (slot == SLOT_TAB_HEAVIEST && currentType != LeaderboardType.HEAVIEST_CATCH) {
            currentType = LeaderboardType.HEAVIEST_CATCH;
            render();
            player.playSound(player.getLocation(), Sound.ITEM_BOOK_PAGE_TURN, 1.0f, 1.2f);
        } else if (slot == SLOT_TAB_WEIGHT && currentType != LeaderboardType.TOTAL_WEIGHT) {
            currentType = LeaderboardType.TOTAL_WEIGHT;
            render();
            player.playSound(player.getLocation(), Sound.ITEM_BOOK_PAGE_TURN, 1.0f, 1.2f);
        } else if (slot == SLOT_TAB_COUNT && currentType != LeaderboardType.TOTAL_FISH) {
            currentType = LeaderboardType.TOTAL_FISH;
            render();
            player.playSound(player.getLocation(), Sound.ITEM_BOOK_PAGE_TURN, 1.0f, 1.2f);
        }
    }

    private ItemStack createGuiItem(Material mat, String name, List<String> lore) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(mm.deserialize(name));
            List<Component> compLore = new ArrayList<>();
            for (String l : lore) {
                compLore.add(mm.deserialize(l));
            }
            meta.lore(compLore);
            item.setItemMeta(meta);
        }
        return item;
    }
}
