package com.apexsions.fishing.gui.admin;

import com.apexsions.fishing.ApexsionsFishing;
import com.apexsions.fishing.gui.dialog.FishingInputGUI;
import com.apexsions.fishing.model.FishingRodData;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Admin Fishing Rod Creator GUI.
 * Persists all properties including enchantments into rods.yml.
 */
public class AdminRodCreatorGUI implements InventoryHolder {

    private final ApexsionsFishing plugin;
    private final Player player;
    private final Inventory inventory;
    private final MiniMessage mm = MiniMessage.miniMessage();

    private String rodId = "custom_rod";
    private String displayName = "<#38bdf8><bold>Pancingan Kustom</bold></#38bdf8>";
    private boolean autoCatch = true;
    private double luckBonus = 0.20;
    private double weightBonus = 0.15;
    private int catchSpeedSeconds = 15;
    private int minLevel = 10;
    private double priceRupiah = 50000;
    private double priceDiamond = 100;
    private boolean unbreakable = true;
    private int customModelData = 0;
    private final Map<Enchantment, Integer> enchants = new LinkedHashMap<>();

    public static final int SLOT_PREVIEW = 13;
    public static final int SLOT_AUTO_CATCH = 10;
    public static final int SLOT_LUCK = 11;
    public static final int SLOT_WEIGHT = 12;
    public static final int SLOT_SPEED = 14;
    public static final int SLOT_MIN_LEVEL = 15;
    public static final int SLOT_UNBREAKABLE = 16;
    public static final int SLOT_CMD = 28;
    public static final int SLOT_ENCHANTS = 29;
    public static final int SLOT_NAME_AND_ID = 30;
    public static final int SLOT_PRICE = 32;
    public static final int SLOT_SAVE = 33;
    public static final int SLOT_GIVE = 40;
    public static final int SLOT_BACK = 49;

    public AdminRodCreatorGUI(@NotNull ApexsionsFishing plugin, @NotNull Player player) {
        this(plugin, player, null);
    }

    public AdminRodCreatorGUI(@NotNull ApexsionsFishing plugin, @NotNull Player player, @Nullable FishingRodData existing) {
        this.plugin = plugin;
        this.player = player;
        this.inventory = Bukkit.createInventory(this, 54, mm.deserialize("<dark_red><bold>Admin Rod Creator</bold></dark_red>"));

        if (existing != null) {
            this.rodId = existing.getId();
            this.displayName = existing.getDisplayName();
            this.autoCatch = existing.isAutoCatch();
            this.luckBonus = existing.getLuckBonus();
            this.weightBonus = existing.getWeightBonus();
            this.catchSpeedSeconds = existing.getCatchSpeedSeconds();
            this.minLevel = existing.getMinLevel();
            this.priceRupiah = existing.getPriceRupiah();
            this.priceDiamond = existing.getPriceDiamond();
            this.unbreakable = existing.isUnbreakable();
            this.customModelData = existing.getCustomModelData();
            this.enchants.putAll(existing.getEnchants());
        }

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

        ItemStack borderGlass = createGuiItem(Material.RED_STAINED_GLASS_PANE, " ", List.of());
        for (int i = 0; i < 54; i++) {
            if (i < 9 || i >= 45 || i % 9 == 0 || i % 9 == 8) {
                inventory.setItem(i, borderGlass);
            }
        }

        inventory.setItem(SLOT_PREVIEW, buildPreviewRod());

        inventory.setItem(SLOT_AUTO_CATCH, createGuiItem(Material.REPEATER,
                "<yellow><bold>Mode Auto-Catch</bold></yellow>",
                List.of(
                        "<gray>Status: " + (autoCatch ? "<green><bold>Aktif</bold></green>" : "<red><bold>Manual</bold></red>") + "</gray>",
                        "",
                        "<yellow>Klik untuk mengubah mode</yellow>"
                )));

        inventory.setItem(SLOT_LUCK, createGuiItem(Material.SUNFLOWER,
                "<gold><bold>Bonus Keberuntungan (Luck %)</bold></gold>",
                List.of(
                        "<gray>Nilai saat ini: <yellow><bold>+" + (int) Math.round(luckBonus * 100) + "%</bold></yellow></gray>",
                        "",
                        "<yellow>Klik Kiri:</yellow> <white>Input angka (0 - 500%)</white>",
                        "<yellow>Klik Kanan:</yellow> <white>+10%</white>",
                        "<yellow>Shift + Kanan:</yellow> <white>-10%</white>"
                )));

        inventory.setItem(SLOT_WEIGHT, createGuiItem(Material.ANVIL,
                "<aqua><bold>Bonus Bobot Ikan (Weight %)</bold></aqua>",
                List.of(
                        "<gray>Nilai saat ini: <gold><bold>+" + (int) Math.round(weightBonus * 100) + "%</bold></gold></gray>",
                        "",
                        "<yellow>Klik Kiri:</yellow> <white>Input angka (0 - 500%)</white>",
                        "<yellow>Klik Kanan:</yellow> <white>+10%</white>",
                        "<yellow>Shift + Kanan:</yellow> <white>-10%</white>"
                )));

        inventory.setItem(SLOT_SPEED, createGuiItem(Material.CLOCK,
                "<light_purple><bold>Jeda Tarikan (Detik)</bold></light_purple>",
                List.of(
                        "<gray>Waktu jeda: <aqua><bold>" + catchSpeedSeconds + " detik</bold></aqua></gray>",
                        "",
                        "<yellow>Klik Kiri:</yellow> <white>Input angka (3 - 120s)</white>",
                        "<yellow>Klik Kanan:</yellow> <white>Lebih cepat (-1s)</white>",
                        "<yellow>Shift + Kanan:</yellow> <white>Lebih lambat (+5s)</white>"
                )));

        inventory.setItem(SLOT_MIN_LEVEL, createGuiItem(Material.EXPERIENCE_BOTTLE,
                "<gold><bold>Syarat Minimal Level</bold></gold>",
                List.of(
                        "<gray>Syarat level: <gold><bold>" + (minLevel > 0 ? "Level " + minLevel + "+" : "Bebas (0)") + "</bold></gold></gray>",
                        "",
                        "<yellow>Klik Kiri:</yellow> <white>Input angka (0 - 100)</white>",
                        "<yellow>Klik Kanan:</yellow> <white>+5 level</white>",
                        "<yellow>Shift + Kanan:</yellow> <white>-5 level</white>"
                )));

        inventory.setItem(SLOT_UNBREAKABLE, createGuiItem(Material.DIAMOND,
                "<aqua><bold>Ketahanan (Unbreakable)</bold></aqua>",
                List.of(
                        "<gray>Status: " + (unbreakable ? "<green><bold>Unbreakable</bold></green>" : "<red><bold>Dapat Rusak</bold></red>") + "</gray>",
                        "",
                        "<yellow>Klik untuk mengubah status</yellow>"
                )));

        inventory.setItem(SLOT_CMD, createGuiItem(Material.PAINTING,
                "<white><bold>Custom Model Data</bold></white>",
                List.of(
                        "<gray>Model Data ID: <yellow><bold>" + customModelData + "</bold></yellow></gray>",
                        "",
                        "<yellow>Klik Kiri:</yellow> <white>Input angka</white>",
                        "<yellow>Klik Kanan:</yellow> <white>+1</white>",
                        "<yellow>Shift + Kanan:</yellow> <white>Reset ke 0</white>"
                )));

        List<String> enchLore = new ArrayList<>();
        enchLore.add("<gray>Enchantment terpasang (ikut disimpan ke rods.yml):</gray>");
        if (enchants.isEmpty()) {
            enchLore.add("<dark_gray>- Tidak ada enchantment</dark_gray>");
        } else {
            for (Map.Entry<Enchantment, Integer> entry : enchants.entrySet()) {
                enchLore.add("<aqua>- " + entry.getKey().getKey().getKey() + " " + entry.getValue() + "</aqua>");
            }
        }
        enchLore.add("");
        enchLore.add("<yellow>Klik untuk siklus preset enchant</yellow>");
        inventory.setItem(SLOT_ENCHANTS, createGuiItem(Material.ENCHANTED_BOOK, "<light_purple><bold>Atur Enchantment</bold></light_purple>", enchLore));

        inventory.setItem(SLOT_NAME_AND_ID, createGuiItem(Material.NAME_TAG,
                "<green><bold>Nama & ID Pancingan</bold></green>",
                List.of(
                        "<gray>ID: <yellow>" + rodId + "</yellow></gray>",
                        "<gray>Nama:</gray> " + displayName,
                        "",
                        "<yellow>Klik Kiri:</yellow> <white>Ubah nama tampilan</white>",
                        "<yellow>Klik Kanan:</yellow> <white>Ubah Rod ID</white>",
                        "<yellow>Shift + Klik:</yellow> <white>Ganti preset cepat</white>"
                )));

        inventory.setItem(SLOT_PRICE, createGuiItem(Material.GOLD_INGOT,
                "<gold><bold>Harga Toko</bold></gold>",
                List.of(
                        "<gray>Rupiah: <yellow><bold>Rp " + String.format("%,d", (long) priceRupiah) + "</bold></yellow></gray>",
                        "<gray>Diamond: <aqua><bold>" + String.format("%,d", (long) priceDiamond) + " Diamond</bold></aqua></gray>",
                        "",
                        "<yellow>Klik Kiri:</yellow> <white>Atur harga Rupiah</white>",
                        "<yellow>Klik Kanan:</yellow> <white>Atur harga Diamond</white>"
                )));

        inventory.setItem(SLOT_SAVE, createGuiItem(Material.WRITABLE_BOOK,
                "<green><bold>Simpan ke Katalog (rods.yml)</bold></green>",
                List.of(
                        "<gray>Simpan semua konfigurasi dan enchantment</gray>",
                        "<gray>ke berkas rods.yml agar tampil di toko.</gray>",
                        "",
                        "<yellow>Klik untuk menyimpan</yellow>"
                )));

        inventory.setItem(SLOT_GIVE, createGuiItem(Material.DISPENSER,
                "<gold><bold>Ambil Pancingan Ini</bold></gold>",
                List.of(
                        "<gray>Berikan 1x pancingan hasil rakitan</gray>",
                        "<gray>langsung ke inventori Anda.</gray>",
                        "",
                        "<yellow>Klik untuk mengambil</yellow>"
                )));

        inventory.setItem(SLOT_BACK, createGuiItem(Material.ARROW,
                "<yellow><bold>Kembali ke Admin Hub</bold></yellow>",
                List.of("<gray>Kembali ke panel admin memancing.</gray>")));
    }

    public ItemStack buildPreviewRod() {
        FishingRodData data = new FishingRodData(
                rodId, displayName, autoCatch, luckBonus, weightBonus,
                catchSpeedSeconds, minLevel, priceRupiah, priceDiamond, unbreakable, customModelData,
                List.of("<gray>Pancingan kustom Apexsions.</gray>"),
                enchants
        );
        return plugin.getRodManager().createRod(data);
    }

    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        int slot = event.getRawSlot();
        ClickType click = event.getClick();

        switch (slot) {
            case SLOT_AUTO_CATCH -> {
                autoCatch = !autoCatch;
                player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1.0f, autoCatch ? 1.5f : 0.8f);
                render();
            }
            case SLOT_LUCK -> {
                if (click.isRightClick()) {
                    int delta = click.isShiftClick() ? -10 : 10;
                    int cur = (int) Math.round(luckBonus * 100);
                    luckBonus = Math.clamp(cur + delta, 0, 500) / 100.0;
                    player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1.0f, delta > 0 ? 1.4f : 0.8f);
                    render();
                } else {
                    player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
                    FishingInputGUI.openNumeric(plugin, player, "Bonus Keberuntungan (Luck %)",
                            "Masukkan persentase bonus keberuntungan:", (int) Math.round(luckBonus * 100), 0, 500,
                            val -> {
                                luckBonus = val / 100.0;
                                player.sendMessage(plugin.prefixedMessage("<green>Bonus luck diatur ke <yellow>+" + val + "%</yellow>.</green>"));
                                open();
                            }, this::open);
                }
            }
            case SLOT_WEIGHT -> {
                if (click.isRightClick()) {
                    int delta = click.isShiftClick() ? -10 : 10;
                    int cur = (int) Math.round(weightBonus * 100);
                    weightBonus = Math.clamp(cur + delta, 0, 500) / 100.0;
                    player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1.0f, delta > 0 ? 1.4f : 0.8f);
                    render();
                } else {
                    player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
                    FishingInputGUI.openNumeric(plugin, player, "Bonus Bobot Ikan (Weight %)",
                            "Masukkan persentase bonus bobot:", (int) Math.round(weightBonus * 100), 0, 500,
                            val -> {
                                weightBonus = val / 100.0;
                                player.sendMessage(plugin.prefixedMessage("<green>Bonus bobot diatur ke <gold>+" + val + "%</gold>.</green>"));
                                open();
                            }, this::open);
                }
            }
            case SLOT_SPEED -> {
                if (click.isRightClick()) {
                    int delta = click.isShiftClick() ? 5 : -1;
                    catchSpeedSeconds = Math.clamp(catchSpeedSeconds + delta, 3, 120);
                    player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_HAT, 1.0f, delta < 0 ? 1.4f : 0.8f);
                    render();
                } else {
                    player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
                    FishingInputGUI.openNumeric(plugin, player, "Jeda Tarikan (Detik)",
                            "Masukkan jeda tarikan dalam detik (3 - 120):", catchSpeedSeconds, 3, 120,
                            val -> {
                                catchSpeedSeconds = val;
                                player.sendMessage(plugin.prefixedMessage("<green>Jeda tarikan diatur ke <aqua>" + val + " detik</aqua>.</green>"));
                                open();
                            }, this::open);
                }
            }
            case SLOT_MIN_LEVEL -> {
                if (click.isRightClick()) {
                    int delta = click.isShiftClick() ? -5 : 5;
                    minLevel = Math.clamp(minLevel + delta, 0, 100);
                    player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, delta > 0 ? 1.4f : 0.8f);
                    render();
                } else {
                    player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
                    FishingInputGUI.openNumeric(plugin, player, "Syarat Minimal Level",
                            "Masukkan minimal level (0 = bebas):", minLevel, 0, 100,
                            val -> {
                                minLevel = val;
                                player.sendMessage(plugin.prefixedMessage("<green>Syarat level diatur ke <yellow>" + (val > 0 ? "Level " + val : "Bebas") + "</yellow>.</green>"));
                                open();
                            }, this::open);
                }
            }
            case SLOT_UNBREAKABLE -> {
                unbreakable = !unbreakable;
                player.playSound(player.getLocation(), Sound.ITEM_ARMOR_EQUIP_DIAMOND, 1.0f, 1.2f);
                render();
            }
            case SLOT_CMD -> {
                if (click.isRightClick()) {
                    customModelData = click.isShiftClick() ? 0 : customModelData + 1;
                    player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.2f);
                    render();
                } else {
                    player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
                    FishingInputGUI.openNumeric(plugin, player, "Custom Model Data ID",
                            "Masukkan Custom Model Data (0 = default):", customModelData, 0, 999999,
                            val -> {
                                customModelData = val;
                                player.sendMessage(plugin.prefixedMessage("<green>Custom Model Data diatur ke <yellow>" + val + "</yellow>.</green>"));
                                open();
                            }, this::open);
                }
            }
            case SLOT_ENCHANTS -> {
                cycleEnchants();
                player.playSound(player.getLocation(), Sound.BLOCK_ENCHANTMENT_TABLE_USE, 1.0f, 1.2f);
                render();
            }
            case SLOT_NAME_AND_ID -> {
                if (click.isShiftClick()) {
                    cyclePresetName();
                    player.playSound(player.getLocation(), Sound.ITEM_BOOK_PAGE_TURN, 1.0f, 1.2f);
                    render();
                } else if (click.isRightClick()) {
                    player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
                    FishingInputGUI.open(plugin, player, "Ubah ID Pancingan",
                            "Masukkan ID unik (huruf kecil, angka, underscore):", rodId,
                            newId -> {
                                String cleanId = newId.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]", "_");
                                if (cleanId.isBlank()) cleanId = "custom_rod";
                                rodId = cleanId;
                                player.sendMessage(plugin.prefixedMessage("<green>Rod ID diubah menjadi <yellow>" + rodId + "</yellow>.</green>"));
                                open();
                            }, this::open);
                } else {
                    player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
                    FishingInputGUI.open(plugin, player, "Ubah Nama Pancingan",
                            "Masukkan nama tampilan (mendukung tag MiniMessage):", displayName,
                            newName -> {
                                if (!newName.isBlank()) {
                                    displayName = newName;
                                    player.sendMessage(plugin.prefixedMessage("<green>Nama tampilan pancingan berhasil diperbarui.</green>"));
                                }
                                open();
                            }, this::open);
                }
            }
            case SLOT_PRICE -> {
                if (click.isRightClick()) {
                    player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
                    FishingInputGUI.openNumeric(plugin, player, "Harga Diamond Toko",
                            "Masukkan harga dalam Diamond:", (int) priceDiamond, 0, 100000,
                            val -> {
                                priceDiamond = val;
                                player.sendMessage(plugin.prefixedMessage("<green>Harga Diamond diatur ke <aqua>" + val + " Diamond</aqua>.</green>"));
                                open();
                            }, this::open);
                } else {
                    player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
                    FishingInputGUI.openNumeric(plugin, player, "Harga Rupiah Toko",
                            "Masukkan harga dalam Rupiah:", (int) priceRupiah, 0, 100000000,
                            val -> {
                                priceRupiah = val;
                                player.sendMessage(plugin.prefixedMessage("<green>Harga Rupiah diatur ke <yellow>Rp " + String.format("%,d", val) + "</yellow>.</green>"));
                                open();
                            }, this::open);
                }
            }
            case SLOT_SAVE -> saveToRodsConfig();
            case SLOT_GIVE -> {
                player.getInventory().addItem(buildPreviewRod());
                player.playSound(player.getLocation(), Sound.ENTITY_ITEM_PICKUP, 1.0f, 1.4f);
                player.sendMessage(plugin.prefixedMessage("<green>Pancingan kustom diberikan ke inventori Anda.</green>"));
            }
            case SLOT_BACK -> {
                new FishingAdminHubGUI(plugin, player).open();
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
            }
            default -> {}
        }
    }

    private void cycleEnchants() {
        if (enchants.isEmpty()) {
            enchants.put(Enchantment.LUCK_OF_THE_SEA, 3);
        } else if (enchants.containsKey(Enchantment.LUCK_OF_THE_SEA) && !enchants.containsKey(Enchantment.LURE)) {
            enchants.put(Enchantment.LURE, 3);
        } else if (enchants.containsKey(Enchantment.LURE) && !enchants.containsKey(Enchantment.UNBREAKING)) {
            enchants.put(Enchantment.UNBREAKING, 3);
            enchants.put(Enchantment.MENDING, 1);
        } else {
            enchants.clear();
        }
    }

    private void cyclePresetName() {
        String[] ids = {"custom_rod", "poseidon_rod", "leviathan_rod", "abyssal_rod", "sovereign_rod"};
        String[] names = {
                "<#38bdf8><bold>Pancingan Kustom</bold></#38bdf8>",
                "<aqua><bold>Pancingan Poseidon</bold></aqua>",
                "<light_purple><bold>Penakluk Leviathan</bold></light_purple>",
                "<green><bold>Pancingan Palung Dalam</bold></green>",
                "<gold><bold>Pancingan Samudra</bold></gold>"
        };

        int curIdx = 0;
        for (int i = 0; i < ids.length; i++) {
            if (ids[i].equalsIgnoreCase(rodId)) {
                curIdx = (i + 1) % ids.length;
                break;
            }
        }
        rodId = ids[curIdx];
        displayName = names[curIdx];
    }

    private void saveToRodsConfig() {
        FishingRodData data = new FishingRodData(
                rodId, displayName, autoCatch, luckBonus, weightBonus,
                catchSpeedSeconds, minLevel, priceRupiah, priceDiamond, unbreakable, customModelData,
                List.of("<gray>Pancingan resmi Apexsions.</gray>"),
                enchants
        );

        plugin.getRodManager().saveRodData(data);
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.9f, 1.2f);
        player.sendMessage(plugin.prefixedMessage("<green>Pancingan <yellow>" + rodId + "</yellow> (beserta "
                + enchants.size() + " enchantment) berhasil disimpan ke <gold>rods.yml</gold>.</green>"));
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
