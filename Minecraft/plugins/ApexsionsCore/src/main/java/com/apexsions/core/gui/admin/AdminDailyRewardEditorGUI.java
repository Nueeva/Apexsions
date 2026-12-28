package com.apexsions.core.gui.admin;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.daily.DailyRewardManager;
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
import java.util.List;
import java.util.Locale;

/**
 * 54-Slot Admin GUI for editing a single day's Daily Login Streak reward (Day 1..7).
 * Styled identically to {@link CoreAdminSubGUI}.
 */
public class AdminDailyRewardEditorGUI implements InventoryHolder {

    private static final List<String> PRESET_KEYS = List.of("", "vote", "common", "rare", "epic", "legendary", "mythic");

    private final ApexsionsCorePlugin plugin;
    private final Player player;
    private final int day;
    private final Inventory inventory;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public AdminDailyRewardEditorGUI(ApexsionsCorePlugin plugin, Player player, int day) {
        this.plugin = plugin;
        this.player = player;
        this.day = Math.max(1, Math.min(7, day));
        this.inventory = Bukkit.createInventory(this, 54, mm.deserialize("<#1e293b><bold>Edit Daily: Hari ke-" + this.day + "</bold></#1e293b>"));
        buildGUI();
    }

    public void open() {
        buildGUI();
        player.openInventory(inventory);
    }

    public void buildGUI() {
        inventory.clear();

        ItemStack border = createGlass(Material.BLACK_STAINED_GLASS_PANE, "<dark_gray> </dark_gray>");
        ItemStack decor = createGlass(Material.ORANGE_STAINED_GLASS_PANE, "<dark_gray> </dark_gray>");
        ItemStack fill = createGlass(Material.GRAY_STAINED_GLASS_PANE, "<dark_gray> </dark_gray>");

        for (int i = 0; i < 54; i++) {
            if (i < 9 || i >= 45 || i % 9 == 0 || i % 9 == 8) {
                inventory.setItem(i, border);
            } else {
                inventory.setItem(i, fill);
            }
        }
        inventory.setItem(1, decor);
        inventory.setItem(7, decor);
        inventory.setItem(46, decor);
        inventory.setItem(52, decor);

        DailyRewardManager manager = plugin.getDailyRewardManager();
        if (manager == null) return;
        DailyRewardManager.DailyRewardTier tier = manager.getTier(day);

        // Slot 4: Preview Header
        inventory.setItem(4, createActionItem(
                day == 7 ? Material.ENDER_CHEST : Material.CHEST,
                "<#f5c542><bold>Preview Hari ke-" + day + "</bold></#f5c542>",
                List.of(
                        "<gray>Label:</gray> <white>" + mm.escapeTags(tier.highlightLabel()) + "</white>",
                        "<gray>Ringkasan:</gray> <white>" + mm.escapeTags(tier.describeRewards()) + "</white>",
                        "",
                        "<green>Semua perubahan otomatis tersimpan ke config.</green>"
                )
        ));

        // Slot 19: Rupiah
        inventory.setItem(19, createActionItem(
                Material.EMERALD,
                "<green><bold>Rupiah</bold></green>",
                List.of(
                        "<gray>Nilai Saat Ini:</gray> <green>Rp " + String.format("%,d", tier.rupiah()) + "</green>",
                        "",
                        "<#f5c542>▸ Klik Kiri</#f5c542> <white>+Rp 1.000</white>",
                        "<aqua>▸ Klik Kanan</aqua> <white>-Rp 1.000</white>",
                        "<gold>▸ Shift + Klik</gold> <white>Ketik angka di chat</white>"
                )
        ));

        // Slot 20: Core XP
        inventory.setItem(20, createActionItem(
                Material.EXPERIENCE_BOTTLE,
                "<aqua><bold>Core XP</bold></aqua>",
                List.of(
                        "<gray>Nilai Saat Ini:</gray> <aqua>" + tier.coreXp() + " XP</aqua>",
                        "",
                        "<#f5c542>▸ Klik Kiri</#f5c542> <white>+50 XP</white>",
                        "<aqua>▸ Klik Kanan</aqua> <white>-50 XP</white>",
                        "<gold>▸ Shift + Klik</gold> <white>Ketik angka di chat</white>"
                )
        ));

        // Slot 21: Virtual Bait
        inventory.setItem(21, createActionItem(
                Material.TROPICAL_FISH,
                "<yellow><bold>Umpan Virtual</bold></yellow>",
                List.of(
                        "<gray>Nilai Saat Ini:</gray> <yellow>" + tier.virtualBait() + " Umpan</yellow>",
                        "<dark_gray>Diberikan jika ApexsionsFishing aktif.</dark_gray>",
                        "",
                        "<#f5c542>▸ Klik Kiri</#f5c542> <white>+10 Umpan</white>",
                        "<aqua>▸ Klik Kanan</aqua> <white>-10 Umpan</white>",
                        "<gold>▸ Shift + Klik</gold> <white>Ketik angka di chat</white>"
                )
        ));

        // Slot 22: Crate Key Type
        String currentKey = tier.crateKeyId() != null ? tier.crateKeyId() : "Tidak Ada";
        inventory.setItem(22, createActionItem(
                Material.TRIPWIRE_HOOK,
                "<light_purple><bold>Jenis Crate Key</bold></light_purple>",
                List.of(
                        "<gray>Key Saat Ini:</gray> <light_purple>" + mm.escapeTags(currentKey) + "</light_purple>",
                        "<dark_gray>Pilihan: vote, common, rare, epic, legendary, mythic</dark_gray>",
                        "",
                        "<#f5c542>▸ Klik Kiri</#f5c542> <white>Key berikutnya</white>",
                        "<aqua>▸ Klik Kanan</aqua> <white>Key sebelumnya</white>",
                        "<gold>▸ Shift + Klik</gold> <white>Ketik ID key di chat</white>"
                )
        ));

        // Slot 23: Crate Key Amount
        inventory.setItem(23, createActionItem(
                Material.CHEST,
                "<light_purple><bold>Jumlah Crate Key</bold></light_purple>",
                List.of(
                        "<gray>Jumlah Saat Ini:</gray> <light_purple>" + tier.crateKeyAmount() + "x</light_purple>",
                        tier.crateKeyId() == null
                                ? "<red>Pilih jenis Crate Key terlebih dahulu.</red>"
                                : "<gray>Key:</gray> <white>" + mm.escapeTags(tier.crateKeyId()) + "</white>",
                        "",
                        "<#f5c542>▸ Klik Kiri</#f5c542> <white>+1 Key</white>",
                        "<aqua>▸ Klik Kanan</aqua> <white>-1 Key</white>",
                        "<gold>▸ Shift + Klik</gold> <white>Ketik angka di chat</white>"
                )
        ));

        // Slot 24: Bonus Vote Keys
        inventory.setItem(24, createActionItem(
                Material.GOLD_NUGGET,
                "<gold><bold>Bonus Vote Key</bold></gold>",
                List.of(
                        "<gray>Jumlah Saat Ini:</gray> <gold>" + tier.bonusVoteKeys() + "x Vote Key</gold>",
                        "",
                        "<#f5c542>▸ Klik Kiri</#f5c542> <white>+1 Vote Key</white>",
                        "<aqua>▸ Klik Kanan</aqua> <white>-1 Vote Key</white>",
                        "<gold>▸ Shift + Klik</gold> <white>Ketik angka di chat</white>"
                )
        ));

        // Slot 25: Highlight Label
        inventory.setItem(25, createActionItem(
                Material.NAME_TAG,
                "<#f5c542><bold>Label Hari</bold></#f5c542>",
                List.of(
                        "<gray>Label Saat Ini:</gray> <white>" + mm.escapeTags(tier.highlightLabel()) + "</white>",
                        "<dark_gray>Maksimal 40 karakter.</dark_gray>",
                        "",
                        "<#f5c542>▸ Klik</#f5c542> <white>Ketik label baru di chat</white>"
                )
        ));

        // Slot 40: Reset this day to default
        inventory.setItem(40, createActionItem(
                Material.REDSTONE_TORCH,
                "<red><bold>Reset Hari ke-" + day + " ke Default</bold></red>",
                List.of(
                        "<gray>Mengembalikan seluruh hadiah hari ini ke nilai bawaan.</gray>",
                        "",
                        "<red>▸ Shift + Klik Kiri</red> <white>Reset hari ini</white>"
                )
        ));

        // Slot 49: Back to Daily Reward List
        inventory.setItem(49, createActionItem(
                Material.OAK_DOOR,
                "<gray><bold>Kembali ke Daftar Hari</bold></gray>",
                List.of("<gray>Kembali ke pilihan Hari 1–7.</gray>")
        ));

        // Slot 53: Close
        inventory.setItem(53, createActionItem(
                Material.BARRIER,
                "<red><bold>Tutup</bold></red>",
                List.of("<gray>Tutup menu editor.</gray>")
        ));
    }

    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        if (!player.hasPermission("apexsions.daily.admin")) {
            player.closeInventory();
            player.sendMessage(mm.deserialize("<#f5c542>Daily Streak</#f5c542> <dark_gray>·</dark_gray> <red>Kamu tidak memiliki izin admin.</red>"));
            return;
        }

        int slot = event.getRawSlot();
        if (slot == 53) {
            player.closeInventory();
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.0f);
            return;
        }
        if (slot == 49) {
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.0f);
            new AdminDailyRewardListGUI(plugin, player).open();
            return;
        }

        DailyRewardManager manager = plugin.getDailyRewardManager();
        if (manager == null) return;
        DailyRewardManager.DailyRewardTier tier = manager.getTier(day);

        switch (slot) {
            case 19 -> handleRupiah(event, manager, tier);
            case 20 -> handleXp(event, manager, tier);
            case 21 -> handleBait(event, manager, tier);
            case 22 -> handleCrateKeyType(event, manager, tier);
            case 23 -> handleCrateKeyAmount(event, manager, tier);
            case 24 -> handleBonusVote(event, manager, tier);
            case 25 -> handleLabel(manager, tier);
            case 40 -> {
                if (event.isShiftClick() && event.isLeftClick()) {
                    manager.resetTierToDefault(day);
                    player.sendMessage(mm.deserialize("<#f5c542>Daily Streak</#f5c542> <dark_gray>·</dark_gray> <green>Hadiah Hari ke-" + day + " dikembalikan ke default.</green>"));
                    player.playSound(player.getLocation(), Sound.BLOCK_ANVIL_USE, 0.7f, 1.2f);
                    buildGUI();
                } else {
                    player.sendMessage(mm.deserialize("<#f5c542>Daily Streak</#f5c542> <dark_gray>·</dark_gray> <yellow>Gunakan <white>Shift + Klik Kiri</white> untuk konfirmasi reset hari ini.</yellow>"));
                    player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.7f, 1.0f);
                }
            }
            default -> {}
        }
    }

    private void handleRupiah(InventoryClickEvent event, DailyRewardManager manager, DailyRewardManager.DailyRewardTier tier) {
        if (event.isShiftClick()) {
            promptLong("Ketik jumlah Rupiah untuk Hari ke-" + day + " (angka >= 0):", value -> {
                manager.updateTier(new DailyRewardManager.DailyRewardTier(
                        day, value, tier.coreXp(), tier.virtualBait(),
                        tier.crateKeyId(), tier.crateKeyAmount(), tier.bonusVoteKeys(), tier.highlightLabel()));
                player.sendMessage(mm.deserialize("<#f5c542>Daily Streak</#f5c542> <dark_gray>·</dark_gray> <green>Rupiah Hari ke-" + day + " diatur ke Rp " + String.format("%,d", value) + ".</green>"));
            });
            return;
        }
        long next = Math.max(0L, tier.rupiah() + (event.isRightClick() ? -1000L : 1000L));
        saveAndRefresh(manager, new DailyRewardManager.DailyRewardTier(
                day, next, tier.coreXp(), tier.virtualBait(),
                tier.crateKeyId(), tier.crateKeyAmount(), tier.bonusVoteKeys(), tier.highlightLabel()));
    }

    private void handleXp(InventoryClickEvent event, DailyRewardManager manager, DailyRewardManager.DailyRewardTier tier) {
        if (event.isShiftClick()) {
            promptLong("Ketik jumlah Core XP untuk Hari ke-" + day + " (angka >= 0):", value -> {
                manager.updateTier(new DailyRewardManager.DailyRewardTier(
                        day, tier.rupiah(), value, tier.virtualBait(),
                        tier.crateKeyId(), tier.crateKeyAmount(), tier.bonusVoteKeys(), tier.highlightLabel()));
                player.sendMessage(mm.deserialize("<#f5c542>Daily Streak</#f5c542> <dark_gray>·</dark_gray> <green>Core XP Hari ke-" + day + " diatur ke " + value + " XP.</green>"));
            });
            return;
        }
        long next = Math.max(0L, tier.coreXp() + (event.isRightClick() ? -50L : 50L));
        saveAndRefresh(manager, new DailyRewardManager.DailyRewardTier(
                day, tier.rupiah(), next, tier.virtualBait(),
                tier.crateKeyId(), tier.crateKeyAmount(), tier.bonusVoteKeys(), tier.highlightLabel()));
    }

    private void handleBait(InventoryClickEvent event, DailyRewardManager manager, DailyRewardManager.DailyRewardTier tier) {
        if (event.isShiftClick()) {
            promptInt("Ketik jumlah Umpan Virtual untuk Hari ke-" + day + " (angka >= 0):", value -> {
                manager.updateTier(new DailyRewardManager.DailyRewardTier(
                        day, tier.rupiah(), tier.coreXp(), value,
                        tier.crateKeyId(), tier.crateKeyAmount(), tier.bonusVoteKeys(), tier.highlightLabel()));
                player.sendMessage(mm.deserialize("<#f5c542>Daily Streak</#f5c542> <dark_gray>·</dark_gray> <green>Umpan Hari ke-" + day + " diatur ke " + value + ".</green>"));
            });
            return;
        }
        int next = Math.max(0, tier.virtualBait() + (event.isRightClick() ? -10 : 10));
        saveAndRefresh(manager, new DailyRewardManager.DailyRewardTier(
                day, tier.rupiah(), tier.coreXp(), next,
                tier.crateKeyId(), tier.crateKeyAmount(), tier.bonusVoteKeys(), tier.highlightLabel()));
    }

    private void handleCrateKeyType(InventoryClickEvent event, DailyRewardManager manager, DailyRewardManager.DailyRewardTier tier) {
        if (event.isShiftClick()) {
            plugin.getAdminChatInputManager().startSession(
                    player,
                    "Ketik ID Crate Key untuk Hari ke-" + day + " (vote/common/rare/epic/legendary/mythic, atau 'none' untuk kosong):",
                    raw -> {
                        String cleaned = raw.trim().toLowerCase(Locale.ROOT);
                        String keyId = (cleaned.isEmpty() || cleaned.equals("none") || cleaned.equals("-")) ? null : cleaned;
                        int amt = keyId == null ? 0 : Math.max(1, tier.crateKeyAmount());
                        manager.updateTier(new DailyRewardManager.DailyRewardTier(
                                day, tier.rupiah(), tier.coreXp(), tier.virtualBait(),
                                keyId, amt, tier.bonusVoteKeys(), tier.highlightLabel()));
                        player.sendMessage(mm.deserialize("<#f5c542>Daily Streak</#f5c542> <dark_gray>·</dark_gray> <green>Crate Key Hari ke-" + day + " diatur ke <white>" + mm.escapeTags(keyId != null ? keyId : "Tidak Ada") + "</white>.</green>"));
                        open();
                    },
                    this::open
            );
            return;
        }
        String current = tier.crateKeyId() != null ? tier.crateKeyId().toLowerCase(Locale.ROOT) : "";
        int idx = PRESET_KEYS.indexOf(current);
        int nextIdx;
        if (idx < 0) {
            nextIdx = 0;
        } else if (event.isRightClick()) {
            nextIdx = (idx - 1 + PRESET_KEYS.size()) % PRESET_KEYS.size();
        } else {
            nextIdx = (idx + 1) % PRESET_KEYS.size();
        }
        String nextKey = PRESET_KEYS.get(nextIdx);
        String keyId = nextKey.isEmpty() ? null : nextKey;
        int amt = keyId == null ? 0 : Math.max(1, tier.crateKeyAmount());
        saveAndRefresh(manager, new DailyRewardManager.DailyRewardTier(
                day, tier.rupiah(), tier.coreXp(), tier.virtualBait(),
                keyId, amt, tier.bonusVoteKeys(), tier.highlightLabel()));
    }

    private void handleCrateKeyAmount(InventoryClickEvent event, DailyRewardManager manager, DailyRewardManager.DailyRewardTier tier) {
        if (tier.crateKeyId() == null) {
            player.sendMessage(mm.deserialize("<#f5c542>Daily Streak</#f5c542> <dark_gray>·</dark_gray> <yellow>Pilih jenis Crate Key terlebih dahulu di tombol sebelah kiri.</yellow>"));
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.7f, 1.0f);
            return;
        }
        if (event.isShiftClick()) {
            promptInt("Ketik jumlah Crate Key untuk Hari ke-" + day + " (angka >= 0):", value -> {
                String keyId = value == 0 ? null : tier.crateKeyId();
                manager.updateTier(new DailyRewardManager.DailyRewardTier(
                        day, tier.rupiah(), tier.coreXp(), tier.virtualBait(),
                        keyId, value, tier.bonusVoteKeys(), tier.highlightLabel()));
                player.sendMessage(mm.deserialize("<#f5c542>Daily Streak</#f5c542> <dark_gray>·</dark_gray> <green>Jumlah Crate Key Hari ke-" + day + " diatur ke " + value + "x.</green>"));
            });
            return;
        }
        int next = Math.max(0, tier.crateKeyAmount() + (event.isRightClick() ? -1 : 1));
        saveAndRefresh(manager, new DailyRewardManager.DailyRewardTier(
                day, tier.rupiah(), tier.coreXp(), tier.virtualBait(),
                next == 0 ? null : tier.crateKeyId(), next, tier.bonusVoteKeys(), tier.highlightLabel()));
    }

    private void handleBonusVote(InventoryClickEvent event, DailyRewardManager manager, DailyRewardManager.DailyRewardTier tier) {
        if (event.isShiftClick()) {
            promptInt("Ketik jumlah Bonus Vote Key untuk Hari ke-" + day + " (angka >= 0):", value -> {
                manager.updateTier(new DailyRewardManager.DailyRewardTier(
                        day, tier.rupiah(), tier.coreXp(), tier.virtualBait(),
                        tier.crateKeyId(), tier.crateKeyAmount(), value, tier.highlightLabel()));
                player.sendMessage(mm.deserialize("<#f5c542>Daily Streak</#f5c542> <dark_gray>·</dark_gray> <green>Bonus Vote Key Hari ke-" + day + " diatur ke " + value + "x.</green>"));
            });
            return;
        }
        int next = Math.max(0, tier.bonusVoteKeys() + (event.isRightClick() ? -1 : 1));
        saveAndRefresh(manager, new DailyRewardManager.DailyRewardTier(
                day, tier.rupiah(), tier.coreXp(), tier.virtualBait(),
                tier.crateKeyId(), tier.crateKeyAmount(), next, tier.highlightLabel()));
    }

    private void handleLabel(DailyRewardManager manager, DailyRewardManager.DailyRewardTier tier) {
        plugin.getAdminChatInputManager().startSession(
                player,
                "Ketik label baru untuk Hari ke-" + day + " (maks 40 karakter):",
                raw -> {
                    String cleaned = raw.trim();
                    if (cleaned.isEmpty()) {
                        player.sendMessage(mm.deserialize("<#f5c542>Daily Streak</#f5c542> <dark_gray>·</dark_gray> <red>Label tidak boleh kosong.</red>"));
                        open();
                        return;
                    }
                    if (cleaned.length() > 40) {
                        cleaned = cleaned.substring(0, 40).trim();
                    }
                    manager.updateTier(new DailyRewardManager.DailyRewardTier(
                            day, tier.rupiah(), tier.coreXp(), tier.virtualBait(),
                            tier.crateKeyId(), tier.crateKeyAmount(), tier.bonusVoteKeys(), cleaned));
                    player.sendMessage(mm.deserialize("<#f5c542>Daily Streak</#f5c542> <dark_gray>·</dark_gray> <green>Label Hari ke-" + day + " diperbarui.</green>"));
                    open();
                },
                this::open
        );
    }

    private void promptLong(String prompt, java.util.function.LongConsumer onValid) {
        plugin.getAdminChatInputManager().startSession(
                player,
                prompt,
                raw -> {
                    try {
                        long val = Long.parseLong(raw.replace(".", "").replace(",", "").trim());
                        if (val < 0) throw new NumberFormatException("negative");
                        onValid.accept(val);
                    } catch (NumberFormatException e) {
                        player.sendMessage(mm.deserialize("<#f5c542>Daily Streak</#f5c542> <dark_gray>·</dark_gray> <red>Masukkan angka bulat yang valid (>= 0).</red>"));
                        player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.7f, 1.0f);
                    }
                    open();
                },
                this::open
        );
    }

    private void promptInt(String prompt, java.util.function.IntConsumer onValid) {
        promptLong(prompt, val -> {
            int clamped = (int) Math.min(Integer.MAX_VALUE, val);
            onValid.accept(clamped);
        });
    }

    private void saveAndRefresh(DailyRewardManager manager, DailyRewardManager.DailyRewardTier updated) {
        manager.updateTier(updated);
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.75f, 1.25f);
        buildGUI();
    }

    private ItemStack createActionItem(Material mat, String name, List<String> loreLines) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(mm.deserialize("<!i>" + name));
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_UNBREAKABLE, ItemFlag.HIDE_ENCHANTS);
            List<Component> components = new ArrayList<>();
            for (String l : loreLines) {
                components.add(l.isEmpty() ? Component.empty() : mm.deserialize("<!i>" + l));
            }
            meta.lore(components);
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
