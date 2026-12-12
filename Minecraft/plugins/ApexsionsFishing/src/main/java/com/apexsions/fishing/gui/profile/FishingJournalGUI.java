package com.apexsions.fishing.gui.profile;

import com.apexsions.fishing.ApexsionsFishing;
import com.apexsions.fishing.model.FishingLootItem;
import com.apexsions.fishing.model.PlayerFishingStats;
import com.apexsions.fishing.service.LootGenerator;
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
import java.util.List;
import java.util.Locale;

/**
 * Fish-o-pedia / Fishing Journal GUI.
 * Uses safe Component composition for rarity badges (fixing broken Secret MiniMessage tags)
 * and displays accurate effective sell price ranges from LootGenerator.calculateFishPrice().
 */
public class FishingJournalGUI implements InventoryHolder {

    private final ApexsionsFishing plugin;
    private final Player player;
    private final Inventory inventory;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public static final int SLOT_HEADER = 4;
    public static final int SLOT_BACK = 49;

    public FishingJournalGUI(@NotNull ApexsionsFishing plugin, @NotNull Player player) {
        this.plugin = plugin;
        this.player = player;
        this.inventory = Bukkit.createInventory(this, 54, mm.deserialize("<dark_aqua><bold>Jurnal Ikan (Fish-o-pedia)</bold></dark_aqua>"));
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

        ItemStack borderGlass = createGuiItem(Material.CYAN_STAINED_GLASS_PANE, " ", List.of());
        for (int i = 0; i < 54; i++) {
            if (i < 9 || i >= 45 || i % 9 == 0 || i % 9 == 8) {
                inventory.setItem(i, borderGlass);
            }
        }

        PlayerFishingStats stats = plugin.getVaultStorageManager().getStats(player.getUniqueId());
        List<FishingLootItem> speciesList = plugin.getLootGenerator().getAllFishSpecies();

        int discoveredCount = 0;
        for (FishingLootItem item : speciesList) {
            if (stats.hasDiscoveredSpecies(item.getId())) {
                discoveredCount++;
            }
        }

        int totalSpecies = speciesList.size();
        int progressPct = totalSpecies > 0 ? (int) Math.round((double) discoveredCount / totalSpecies * 100.0) : 0;

        inventory.setItem(SLOT_HEADER, createGuiItem(Material.WRITABLE_BOOK,
                "<#38bdf8><bold>Koleksi Spesies Ikan Apexsions</bold></#38bdf8>",
                List.of(
                        "<gray>Progres penemuan: <gold><bold>" + discoveredCount + " / " + totalSpecies + " spesies (" + progressPct + "%)</bold></gold></gray>",
                        "",
                        "<dark_gray>Tangkap seluruh spesies di perairan Apexsions</dark_gray>",
                        "<dark_gray>untuk melengkapi catatan jurnal Anda.</dark_gray>"
                )));

        int[] contentSlots = {
                10, 11, 12, 13, 14, 15, 16,
                19, 20, 21, 22, 23, 24, 25,
                28, 29, 30, 31, 32, 33, 34,
                37, 38, 39, 40, 41, 42, 43
        };

        for (int i = 0; i < speciesList.size() && i < contentSlots.length; i++) {
            int slot = contentSlots[i];
            FishingLootItem species = speciesList.get(i);
            boolean discovered = stats.hasDiscoveredSpecies(species.getId());

            if (discovered) {
                double pb = stats.getPersonalBest(species.getId());
                long minSellPrice = LootGenerator.calculateFishPrice(
                        species.getBasePrice(), species.getMinWeight(), species.getMinWeight(), species.getMaxWeight());
                long maxSellPrice = LootGenerator.calculateFishPrice(
                        species.getBasePrice(), species.getMaxWeight(), species.getMinWeight(), species.getMaxWeight());

                ItemStack item = new ItemStack(species.getMaterial());
                ItemMeta meta = item.getItemMeta();
                if (meta != null) {
                    meta.displayName(mm.deserialize(species.getDisplayName()));
                    if (species.getCustomModelData() > 0) {
                        meta.setCustomModelData(species.getCustomModelData());
                    }
                    List<Component> lore = new ArrayList<>();
                    lore.add(Component.empty());
                    lore.add(mm.deserialize("<gray>Kelangkaan:</gray> ").append(species.getRarity().getFormattedComponent()));
                    lore.add(mm.deserialize("<green>Status: Sudah ditemukan</green>"));
                    lore.add(mm.deserialize("<gray>Rekor pribadi (PB):</gray> <gold><bold>" + String.format(Locale.US, "%.2f", pb) + " kg</bold></gold>"));
                    lore.add(mm.deserialize("<gray>Bobot normal:</gray> <white>" + String.format(Locale.US, "%.1f", species.getMinWeight())
                            + " - " + String.format(Locale.US, "%.1f", species.getMaxWeight()) + " kg</white>"));
                    lore.add(mm.deserialize("<gray>Kisaran harga jual:</gray> <gold>Rp " + String.format("%,d", minSellPrice)
                            + " - Rp " + String.format("%,d", maxSellPrice) + "</gold>"));
                    if (!species.getDescription().isEmpty()) {
                        lore.add(Component.empty());
                        lore.add(mm.deserialize("<dark_gray>" + species.getDescription() + "</dark_gray>"));
                    }
                    meta.lore(lore);
                    item.setItemMeta(meta);
                }
                inventory.setItem(slot, item);
            } else {
                // Use Component composition so gradient tags (e.g. SECRET) never break!
                ItemStack unknown = new ItemStack(Material.GRAY_DYE);
                ItemMeta meta = unknown.getItemMeta();
                if (meta != null) {
                    meta.displayName(mm.deserialize("<dark_gray><bold>??? (Belum Ditemukan)</bold></dark_gray>"));
                    List<Component> lore = new ArrayList<>();
                    lore.add(Component.empty());
                    lore.add(mm.deserialize("<gray>Kelangkaan:</gray> ").append(species.getRarity().getFormattedComponent()));
                    lore.add(mm.deserialize("<red>Status: Belum ditemukan</red>"));
                    lore.add(Component.empty());
                    lore.add(mm.deserialize("<dark_gray>Pancing di perairan Apexsions untuk</dark_gray>"));
                    lore.add(mm.deserialize("<dark_gray>menemukan dan mencatat spesies ini.</dark_gray>"));
                    meta.lore(lore);
                    unknown.setItemMeta(meta);
                }
                inventory.setItem(slot, unknown);
            }
        }

        inventory.setItem(SLOT_BACK, createGuiItem(Material.ARROW,
                "<yellow><bold>Kembali ke Profil</bold></yellow>",
                List.of("<gray>Klik untuk kembali ke profil memancing.</gray>")));
    }

    public void handleClick(@NotNull InventoryClickEvent event) {
        event.setCancelled(true);
        if (event.getRawSlot() == SLOT_BACK) {
            new FishingProfileGUI(plugin, player).open();
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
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
