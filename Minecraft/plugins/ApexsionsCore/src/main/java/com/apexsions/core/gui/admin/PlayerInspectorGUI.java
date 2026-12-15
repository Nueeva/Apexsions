package com.apexsions.core.gui.admin;

import com.apexsions.core.ApexsionsCorePlugin;
import com.apexsions.core.level.xp.XpSource;
import com.apexsions.core.player.PlayerData;
import com.apexsions.core.region.Region;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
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
import java.util.UUID;

/**
 * 54-Slot Deep Player Inspector & Control Center.
 * Provides Full Access to balances, progression, kingdom allegiance, inventory viewing, titles, cosmetics, and moderation.
 */
public class PlayerInspectorGUI implements InventoryHolder {

    private final ApexsionsCorePlugin plugin;
    private final Player admin;
    private final Player target;
    private final Inventory inventory;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public PlayerInspectorGUI(ApexsionsCorePlugin plugin, Player admin, Player target) {
        this.plugin = plugin;
        this.admin = admin;
        this.target = target;
        this.inventory = Bukkit.createInventory(this, 54, mm.deserialize("<#f5c542><bold>Inspeksi Pemain:</bold></#f5c542> <white>" + target.getName() + "</white>"));
        buildGUI();
    }

    public void open() {
        if (!target.isOnline()) {
            admin.sendMessage(mm.deserialize("<red>Pemain target sudah tidak berada di server.</red>"));
            new PlayerManagerGUI(plugin, admin).open();
            return;
        }
        buildGUI();
        admin.openInventory(inventory);
    }

    public void buildGUI() {
        inventory.clear();

        ItemStack borderPane = createGlass(Material.BLACK_STAINED_GLASS_PANE, "<dark_gray> </dark_gray>");
        ItemStack decorPane = createGlass(Material.ORANGE_STAINED_GLASS_PANE, "<dark_gray> </dark_gray>");

        // Border
        for (int i = 0; i < 54; i++) {
            if (i < 9 || i >= 45 || i % 9 == 0 || i % 9 == 8) {
                inventory.setItem(i, borderPane);
            }
        }
        inventory.setItem(1, decorPane);
        inventory.setItem(7, decorPane);
        inventory.setItem(46, decorPane);
        inventory.setItem(52, decorPane);

        // Header Slot 4: Player Full Info Skull
        inventory.setItem(4, createPlayerSummarySkull());

        // Row 2: Economic Modifiers (Slots 10..16)
        inventory.setItem(10, createActionItem(Material.RED_DYE, "<red><bold>- Rp 100.000</bold></red>",
                List.of("<gray>Kurangi saldo target sebesar <red>Rp 100.000</red>.</gray>", "<#f5c542>Klik untuk mengurangi.</#f5c542>")));
        inventory.setItem(11, createActionItem(Material.ORANGE_DYE, "<red><bold>- Rp 10.000</bold></red>",
                List.of("<gray>Kurangi saldo target sebesar <red>Rp 10.000</red>.</gray>", "<#f5c542>Klik untuk mengurangi.</#f5c542>")));
        inventory.setItem(12, createActionItem(Material.LIME_DYE, "<green><bold>+ Rp 10.000</bold></green>",
                List.of("<gray>Tambah saldo target sebesar <green>Rp 10.000</green>.</gray>", "<#f5c542>Klik untuk menambah.</#f5c542>")));
        inventory.setItem(13, createActionItem(Material.EMERALD, "<green><bold>+ Rp 100.000</bold></green>",
                List.of("<gray>Tambah saldo target sebesar <green>Rp 100.000</green>.</gray>", "<#f5c542>Klik untuk menambah.</#f5c542>")));
        inventory.setItem(14, createActionItem(Material.GOLD_BLOCK, "<#f5c542><bold>+ Rp 1.000.000</bold></#f5c542>",
                List.of("<gray>Tambah saldo target sebesar <#f5c542>Rp 1.000.000</#f5c542>.</gray>", "<#f5c542>Klik untuk menambah.</#f5c542>")));
        inventory.setItem(15, createActionItem(Material.RAW_GOLD, "<#f5c542><bold>Atur Saldo Rupiah</bold></#f5c542>",
                List.of("<gray>Tentukan nominal saldo Rupiah target secara bebas.</gray>", "<#f5c542>Klik untuk input nominal.</#f5c542>")));
        inventory.setItem(16, createActionItem(Material.DIAMOND, "<aqua><bold>Atur Saldo Diamond</bold></aqua>",
                List.of("<gray>Berikan atau kurangi saldo Diamond pemain.</gray>", "<#f5c542>Klik untuk input nominal.</#f5c542>")));

        // Row 3: Progression, Kingdom & Monarch (Slots 19..26)
        inventory.setItem(19, createActionItem(Material.REDSTONE, "<red><bold>-1 Level</bold></red>",
                List.of("<gray>Turunkan 1 Level Karakter pemain.</gray>", "<#f5c542>Klik untuk mengurangi level.</#f5c542>")));
        inventory.setItem(20, createActionItem(Material.GLOWSTONE_DUST, "<green><bold>+1 Level</bold></green>",
                List.of("<gray>Naikkan 1 Level Karakter pemain secara instan.</gray>", "<#f5c542>Klik untuk menaikkan level.</#f5c542>")));
        inventory.setItem(21, createActionItem(Material.EXPERIENCE_BOTTLE, "<aqua><bold>+ 1.000 XP</bold></aqua>",
                List.of("<gray>Beri 1.000 Progression XP.</gray>", "<#f5c542>Klik untuk menambah XP.</#f5c542>")));
        inventory.setItem(22, createActionItem(Material.NETHER_STAR, "<#f5c542><bold>Atur Level Bebas</bold></#f5c542>",
                List.of("<gray>Atur Level Karakter target (1 - 100).</gray>", "<#f5c542>Klik untuk input angka level.</#f5c542>")));
        inventory.setItem(23, createActionItem(Material.GOLD_INGOT, "<#f5c542><bold>Pindah ke Zenithar</bold></#f5c542>",
                List.of("<gray>Ubah kerajaan menjadi <#f5c542><bold>Zenithar</bold></#f5c542>.</gray>",
                        "<#f5c542>Klik Kiri</#f5c542> <dark_gray>·</dark_gray> <white>Tetapkan kerajaan</white>",
                        "<red>Klik Kanan</red> <dark_gray>·</dark_gray> <white>Reset (belum memilih)</white>")));
        inventory.setItem(24, createActionItem(Material.BLAZE_POWDER, "<red><bold>Pindah ke Solterra</bold></red>",
                List.of("<gray>Ubah kerajaan menjadi <red><bold>Solterra</bold></red>.</gray>",
                        "<#f5c542>Klik Kiri</#f5c542> <dark_gray>·</dark_gray> <white>Tetapkan kerajaan</white>",
                        "<red>Klik Kanan</red> <dark_gray>·</dark_gray> <white>Reset (belum memilih)</white>")));
        inventory.setItem(25, createActionItem(Material.LILY_PAD, "<green><bold>Pindah ke Sylvamoor</bold></green>",
                List.of("<gray>Ubah kerajaan menjadi <green><bold>Sylvamoor</bold></green>.</gray>",
                        "<#f5c542>Klik Kiri</#f5c542> <dark_gray>·</dark_gray> <white>Tetapkan kerajaan</white>",
                        "<red>Klik Kanan</red> <dark_gray>·</dark_gray> <white>Reset (belum memilih)</white>")));

        String pKingdom = plugin.getApi().getPlayerRegionKey(target.getUniqueId());
        String kingName = plugin.getConfigManager().getKingdomKing(pKingdom);
        boolean isMonarch = kingName != null && kingName.equalsIgnoreCase(target.getName());

        inventory.setItem(26, createActionItem(Material.DRAGON_HEAD,
                isMonarch ? "<red><bold>Cabut Status Raja</bold></red>" : "<#f5c542><bold>Angkat Menjadi Raja</bold></#f5c542>",
                List.of(
                        "<gray>Status Saat Ini: " + (isMonarch ? "<#f5c542><bold>Raja Kerajaan (" + pKingdom + ")</bold></#f5c542>" : "<white>Rakyat Biasa</white>") + "</gray>",
                        "<gray>Memberikan hak veto, takhta, dan gelar kehormatan.</gray>",
                        "<#f5c542>Klik untuk ubah status Raja.</#f5c542>"
                )));

        // Row 4: Moderation & Utilities (Slots 28..35)
        inventory.setItem(28, createActionItem(Material.ENDER_PEARL, "<aqua><bold>Teleport ke Pemain</bold></aqua>",
                List.of("<gray>Teleportasikan dirimu ke posisi pemain ini.</gray>", "<#f5c542>Klik untuk teleport.</#f5c542>")));
        inventory.setItem(29, createActionItem(Material.CHORUS_FRUIT, "<light_purple><bold>Tarik Pemain ke Sini</bold></light_purple>",
                List.of("<gray>Teleportasikan pemain ini ke posisimu.</gray>", "<#f5c542>Klik untuk menarik pemain.</#f5c542>")));
        inventory.setItem(30, createActionItem(Material.CHEST, "<#f5c542><bold>Lihat Inventori (Live)</bold></#f5c542>",
                List.of("<gray>Buka dan inspeksi inventori live pemain.</gray>", "<#f5c542>Klik untuk membuka inventori.</#f5c542>")));
        inventory.setItem(31, createActionItem(Material.ENDER_CHEST, "<dark_purple><bold>Buka Ender Chest</bold></dark_purple>",
                List.of("<gray>Buka dan inspeksi EnderChest pemain.</gray>", "<#f5c542>Klik untuk membuka EnderChest.</#f5c542>")));
        inventory.setItem(32, createActionItem(Material.GOLDEN_APPLE, "<green><bold>Pulihkan (Heal & Feed)</bold></green>",
                List.of("<gray>Pulihkan darah, lapar, dan hilangkan debuff.</gray>", "<#f5c542>Klik untuk memulihkan.</#f5c542>")));
        inventory.setItem(33, createActionItem(Material.COMPASS, "<light_purple><bold>GameMode: " + target.getGameMode().name() + "</bold></light_purple>",
                List.of("<gray>Ubah GameMode pemain (Survival, Creative, Adventure, Spectator).</gray>", "<#f5c542>Klik untuk ganti GameMode.</#f5c542>")));
        inventory.setItem(34, createActionItem(Material.IRON_BOOTS, "<red><bold>Kick Pemain</bold></red>",
                List.of("<gray>Keluarkan pemain dari server.</gray>", "<#f5c542>Klik untuk kick.</#f5c542>")));

        boolean isTargetVanished = plugin.getVanishManager() != null && plugin.getVanishManager().isVanished(target);
        inventory.setItem(35, createActionItem(Material.ENDER_EYE,
                isTargetVanished ? "<red><bold>Vanish: Aktif</bold></red>" : "<green><bold>Vanish: Nonaktif</bold></green>",
                List.of(
                        "<gray>Status: " + (isTargetVanished ? "<red><bold>Tak terlihat (Vanished)</bold></red>" : "<green><bold>Terlihat (Visible)</bold></green>") + "</gray>",
                        "<gray>Sembunyikan pemain dari dunia dan daftar TAB.</gray>",
                        "<#f5c542>Klik untuk ubah mode Vanish.</#f5c542>"
                )));

        // Slot 38: BattlePass Quick Control
        String bpBadge = BattlePassGivePassGUI.resolvePlayerPassBadge(target.getUniqueId());
        int bpTier = BattlePassGivePassGUI.resolvePlayerTier(target.getUniqueId());
        inventory.setItem(38, createActionItem(Material.ENCHANTED_BOOK, "<light_purple><bold>Kontrol BattlePass</bold></light_purple>",
                List.of(
                        "<gray>Pass Aktif: " + bpBadge + "</gray>",
                        "<gray>BattlePass Tier: <#f5c542>Tier " + bpTier + "</#f5c542></gray>",
                        "",
                        "<green>Klik Kiri</green> <dark_gray>·</dark_gray> <gray>Berikan Sio Pass</gray>",
                        "<light_purple>Klik Kanan</light_purple> <dark_gray>·</dark_gray> <gray>Berikan Exsio Pass</gray>",
                        "<aqua>Shift + Klik</aqua> <dark_gray>·</dark_gray> <gray>Naikkan +1 Tier BP</gray>"
                )));

        // Slot 39: Last Death Coordinates & Teleport
        com.apexsions.core.player.DeathRecord deathRec = plugin.getDeathCoordinateManager() != null
                ? plugin.getDeathCoordinateManager().getLatestDeathRecord(target.getUniqueId())
                : null;
        List<String> deathLore = new java.util.ArrayList<>();
        if (deathRec != null) {
            double dist = deathRec.getDistance(admin.getLocation());
            String dStr = dist >= 0 ? String.format(java.util.Locale.ROOT, "%,.1f", dist) + " blok" : "Dimensi Berbeda (" + deathRec.getDimensionDisplay() + ")";
            deathLore.add("<gray>Dimensi: <white>" + deathRec.getDimensionDisplay() + "</white></gray>");
            deathLore.add("<gray>Koordinat: <#f5c542><bold>X: " + (int) deathRec.x() + ", Y: " + (int) deathRec.y() + ", Z: " + (int) deathRec.z() + "</bold></#f5c542></gray>");
            deathLore.add("<gray>Jarak: <aqua>" + dStr + "</aqua></gray>");
            deathLore.add("<gray>Waktu: <white>" + deathRec.getTimeAgoFormatted() + "</white></gray>");
            deathLore.add("<gray>Penyebab: <red>" + (deathRec.deathCause() != null ? deathRec.deathCause() : "Tidak diketahui") + "</red></gray>");
            deathLore.add("");
            deathLore.add("<green>Klik Kiri</green> <dark_gray>·</dark_gray> <gray>Cetak info lengkap ke chat</gray>");
            deathLore.add("<red>Klik Kanan / Shift</red> <dark_gray>·</dark_gray> <gray>Teleport admin ke lokasi kematian</gray>");
        } else {
            deathLore.add("<gray>Pemain ini belum memiliki catatan kematian.</gray>");
        }
        inventory.setItem(39, createActionItem(Material.RECOVERY_COMPASS, "<red><bold>Titik Kematian Terakhir</bold></red>", deathLore));

        // Slot 41: Player Pose & Emotes Control
        String currentPose = plugin.getPoseManager() != null
                ? plugin.getPoseManager().getActivePose(target).getDisplayName()
                : "Berdiri";
        boolean isSitting = plugin.getPoseManager() != null && plugin.getPoseManager().isSitting(target);
        inventory.setItem(41, createActionItem(Material.OAK_STAIRS, "<#f5c542><bold>Kontrol Pose & Emote</bold></#f5c542>",
                List.of(
                        "<gray>Pose Saat Ini: <white>" + currentPose + "</white></gray>",
                        "<gray>Status Duduk: " + (isSitting ? "<green>Sedang Duduk</green>" : "<gray>Tidak</gray>") + "</gray>",
                        "",
                        "<green>Klik Kiri</green> <dark_gray>·</dark_gray> <gray>Dudukkan / berdirikan target (/sit)</gray>",
                        "<aqua>Klik Kanan</aqua> <dark_gray>·</dark_gray> <gray>Buat target merangkak (/crawl)</gray>",
                        "<light_purple>Shift + Klik Kiri</light_purple> <dark_gray>·</dark_gray> <gray>Buat target tiduran (/lay)</gray>",
                        "<red>Shift + Klik Kanan</red> <dark_gray>·</dark_gray> <gray>Paksa berdiri (/pose stand)</gray>"
                )));

        // Slot 42: Switch Target Rank
        String targetRank = plugin.getLuckPermsHook() != null ? plugin.getLuckPermsHook().getPlayerRankKey(target) : "wanderer";
        boolean viewerHasPack = plugin.getApi() != null && plugin.getApi().hasCustomResourcePack(admin.getUniqueId());
        inventory.setItem(42, createActionItem(Material.NAME_TAG, "<#f5c542><bold>Ubah Rank Pemain</bold></#f5c542>",
                List.of(
                        "<gray>Rank Saat Ini:</gray> " + com.apexsions.core.api.IdentityFormatter.formatRankBadgeForViewer(targetRank, viewerHasPack),
                        "<gray>Buka Rank Switcher GUI untuk mengubah rank target.</gray>",
                        "",
                        "<#f5c542>Klik untuk membuka Rank Switcher.</#f5c542>"
                )));

        // Bottom Navigation (Slots 40, 49)
        ItemStack backList = createActionItem(Material.ARROW, "<#f5c542><bold>Kembali ke Daftar Pemain</bold></#f5c542>",
                List.of("<gray>Kembali ke daftar pemain online.</gray>"));
        inventory.setItem(40, backList);

        ItemStack backHub = createActionItem(Material.OAK_DOOR, "<gray><bold>Kembali ke Admin Hub</bold></gray>",
                List.of("<gray>Kembali ke menu utama panel administrasi.</gray>"));
        inventory.setItem(49, backHub);
    }

    private ItemStack createPlayerSummarySkull() {
        ItemStack skull = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta sm = (SkullMeta) skull.getItemMeta();
        if (sm != null) {
            sm.setOwningPlayer(target);
            sm.displayName(mm.deserialize("<#f5c542><bold>Profil:</bold></#f5c542> <white>" + target.getName() + "</white>"));

            PlayerData data = plugin.getPlayerDataService().getCached(target.getUniqueId()).orElse(null);
            int level = data != null ? data.getLevel() : 1;
            long xp = data != null ? data.getXp() : 0;
            long reqXp = plugin.getLevelFormula().getRequiredXpForNextLevel(level);
            String title = plugin.getLevelManager().getLevelTitle(target.getUniqueId());
            String kName = "Belum Memilih Kerajaan";
            if (data != null && data.getRegionId() != null) {
                kName = plugin.getRegionManager().getRegion(data.getRegionId()).map(Region::getDisplayName).orElse("Belum Memilih Kerajaan");
            }

            String pKingdom = plugin.getApi().getPlayerRegionKey(target.getUniqueId());
            String kingName = plugin.getConfigManager().getKingdomKing(pKingdom);
            boolean isMonarch = kingName != null && kingName.equalsIgnoreCase(target.getName());

            double balance = getPlayerRupiah(target);
            double diaBal = getPlayerDiamond(target);

            List<Component> lore = new ArrayList<>();
            lore.add(mm.deserialize("<gray>UUID:</gray> <dark_gray>" + target.getUniqueId() + "</dark_gray>"));
            lore.add(mm.deserialize("<gray>Kerajaan:</gray> <gold><bold>" + kName + "</bold></gold>" + (isMonarch ? " <yellow><bold>[RAJA]</bold></yellow>" : "")));
            lore.add(mm.deserialize("<gray>Level Karakter:</gray> <yellow>Lv. " + level + "</yellow> <gray>(" + title + ")</gray>"));
            lore.add(mm.deserialize("<gray>Progress XP:</gray> <aqua>" + xp + " / " + (reqXp == Long.MAX_VALUE ? "MAX" : reqXp) + " XP</aqua>"));
            lore.add(mm.deserialize("<gray>Saldo Rupiah:</gray> <green><bold>Rp " + String.format("%,.0f", balance) + "</bold></green>"));
            lore.add(mm.deserialize("<gray>Saldo Diamond:</gray> <aqua><bold>" + String.format("%,.0f", diaBal) + " Diamond</bold></aqua>"));
            lore.add(mm.deserialize("<gray>Darah / Lapar:</gray> <red>" + (int) target.getHealth() + "/" + (int) target.getMaxHealth() + " HP</red> <gray>•</gray> <gold>" + target.getFoodLevel() + "/20</gold>"));
            lore.add(mm.deserialize("<gray>GameMode:</gray> <white>" + target.getGameMode().name() + "</white> <gray>• Ping:</gray> <green>" + target.getPing() + "ms</green>"));
            lore.add(mm.deserialize("<gray>Lokasi:</gray> <white>" + target.getWorld().getName() + " (" + target.getLocation().getBlockX() + ", " + target.getLocation().getBlockY() + ", " + target.getLocation().getBlockZ() + ")</white>"));
            lore.add(Component.empty());
            lore.add(mm.deserialize("<green>● Status: Full Control Connected</green>"));
            sm.lore(lore);
            skull.setItemMeta(sm);
        }
        return skull;
    }

    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        int slot = event.getRawSlot();

        if (!target.isOnline()) {
            admin.sendMessage(mm.deserialize("<red>Pemain target sudah keluar dari server.</red>"));
            admin.closeInventory();
            return;
        }

        // Economic Actions
        if (slot == 10) { // -100k
            modifyBalance(-100000);
            return;
        }
        if (slot == 11) { // -10k
            modifyBalance(-10000);
            return;
        }
        if (slot == 12) { // +10k
            modifyBalance(10000);
            return;
        }
        if (slot == 13) { // +100k
            modifyBalance(100000);
            return;
        }
        if (slot == 14) { // +1M
            modifyBalance(1000000);
            return;
        }
        if (slot == 15) { // Set Saldo Custom
            plugin.getAdminChatInputManager().startSession(admin,
                    "Ketik nominal Saldo Rupiah baru untuk " + target.getName() + " (contoh: 250000):",
                    input -> {
                        try {
                            double newBal = Double.parseDouble(input.replaceAll("[^0-9.-]", ""));
                            if (newBal < 0) newBal = 0;
                            double current = getPlayerRupiah(target);
                            double delta = newBal - current;
                            modifyBalance(delta);
                            admin.sendMessage(mm.deserialize("<green>✓ Saldo Rupiah " + target.getName() + " berhasil diubah menjadi <yellow>Rp " + String.format("%,.0f", newBal) + "</yellow>!</green>"));
                            admin.playSound(admin.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.8f, 1.4f);
                        } catch (NumberFormatException e) {
                            admin.sendMessage(mm.deserialize("<red>Nominal angka tidak valid!</red>"));
                        }
                        open();
                    },
                    this::open
            );
            return;
        }
        if (slot == 16) { // Set Diamond Custom
            plugin.getAdminChatInputManager().startSession(admin,
                    "Ketik jumlah Diamond yang ingin diberikan ke " + target.getName() + " (contoh: 50):",
                    input -> {
                        try {
                            double dia = Double.parseDouble(input.replaceAll("[^0-9.-]", ""));
                            if (dia > 0) {
                                boolean addedEco = false;
                                try {
                                    Class<?> providerClass = Class.forName("com.apexsions.economy.api.ApexsionsEconomyProvider");
                                    if ((boolean) providerClass.getMethod("isAvailable").invoke(null)) {
                                        Object api = providerClass.getMethod("get").invoke(null);
                                        api.getClass().getMethod("deposit", UUID.class, String.class, double.class).invoke(api, target.getUniqueId(), "diamond", dia);
                                        addedEco = true;
                                    }
                                } catch (Throwable ignored) {}
                                admin.sendMessage(mm.deserialize("<#f5c542>Apexsions</#f5c542> <dark_gray>·</dark_gray> <green>Memberikan <aqua>" + String.format("%,.0f", dia) + " Diamond</aqua> ke <white>" + target.getName() + "</white>.</green>"));
                                target.sendMessage(mm.deserialize("<#f5c542>Apexsions</#f5c542> <dark_gray>·</dark_gray> <green>Kamu menerima <aqua>" + String.format("%,.0f", dia) + " Diamond</aqua> dari Administrator.</green>"));
                            }
                            admin.playSound(admin.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.8f, 1.4f);
                        } catch (Exception e) {
                            admin.sendMessage(mm.deserialize("<#f5c542>Apexsions</#f5c542> <dark_gray>·</dark_gray> <red>Jumlah Diamond tidak valid.</red>"));
                        }
                        open();
                    },
                    this::open
            );
            return;
        }

        // Progression, Kingdom & Monarch
        if (slot == 19) { // -1 Level
            int currentLvl = plugin.getLevelManager().getLevel(target.getUniqueId());
            plugin.getLevelManager().setLevel(target.getUniqueId(), Math.max(1, currentLvl - 1));
            admin.playSound(admin.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.8f, 1.2f);
            buildGUI();
            return;
        }
        if (slot == 20) { // +1 Level
            int currentLvl = plugin.getLevelManager().getLevel(target.getUniqueId());
            plugin.getLevelManager().setLevel(target.getUniqueId(), Math.min(100, currentLvl + 1));
            admin.playSound(admin.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.8f, 1.4f);
            buildGUI();
            return;
        }
        if (slot == 21) { // +1000 XP
            plugin.getLevelManager().addXp(target.getUniqueId(), 1000, XpSource.ADMIN);
            admin.playSound(admin.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.8f, 1.4f);
            buildGUI();
            return;
        }
        if (slot == 22) { // Set Level Custom
            plugin.getAdminChatInputManager().startSession(admin,
                    "Ketik Level baru untuk " + target.getName() + " (1 - 100):",
                    input -> {
                        try {
                            int lvl = Integer.parseInt(input.replaceAll("[^0-9]", ""));
                            plugin.getLevelManager().setLevel(target.getUniqueId(), lvl);
                            admin.sendMessage(mm.deserialize("<green>✓ Level " + target.getName() + " berhasil diubah ke <gold>Lv. " + lvl + "</gold>!</green>"));
                            admin.playSound(admin.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.8f, 1.4f);
                        } catch (Exception e) {
                            admin.sendMessage(mm.deserialize("<red>Angka level tidak valid!</red>"));
                        }
                        open();
                    },
                    this::open
            );
            return;
        }
        if (slot == 23 || slot == 24 || slot == 25) {
            if (event.isRightClick()) {
                String oldK = plugin.getApi().getPlayerRegionKey(target.getUniqueId());
                plugin.getPlayerDataService().updateRegion(target.getUniqueId(), null);
                admin.sendMessage(mm.deserialize("<yellow>✓ Afiliasi kerajaan " + target.getName() + " berhasil di-reset (Belum Memilih)!</yellow>"));
                target.sendMessage(mm.deserialize("<yellow>⚠️ Afiliasi kerajaanmu telah di-reset oleh administrator. Kamu dapat memilih kembali via <gold>/kingdom choose</gold>.</yellow>"));
                admin.playSound(admin.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.8f, 1.0f);
                if (plugin.getWebBridgeService() != null) {
                    plugin.getWebBridgeService().sendAuditLogAsync(
                            admin.getName(), "KINGDOM_ACTION", target.getUniqueId().toString(), target.getName(),
                            oldK != null ? oldK : "NONE", "NONE", "Afiliasi kerajaan di-reset via In-Game PlayerInspectorGUI", "SUCCESS"
                    );
                }
                buildGUI();
                return;
            }
            String kKey = (slot == 23) ? "ZENITHAR" : (slot == 24 ? "SOLTERRA" : "SYLVAMOOR");
            changeKingdom(kKey);
            return;
        }
        if (slot == 26) { // Toggle Monarch
            toggleMonarch();
            return;
        }

        // Moderation & Utilities
        if (slot == 28) { // TP to Player
            admin.teleport(target.getLocation());
            admin.sendMessage(mm.deserialize("<green>✓ Teleportasi ke <yellow>" + target.getName() + "</yellow> berhasil!</green>"));
            admin.playSound(admin.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 0.8f, 1.2f);
            admin.closeInventory();
            return;
        }
        if (slot == 29) { // Pull Player to Admin
            target.teleport(admin.getLocation());
            admin.sendMessage(mm.deserialize("<green>✓ <yellow>" + target.getName() + "</yellow> berhasil ditarik ke posisimu!</green>"));
            admin.playSound(admin.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 0.8f, 1.2f);
            admin.closeInventory();
            return;
        }
        if (slot == 30) { // View Inv Live
            admin.playSound(admin.getLocation(), Sound.BLOCK_CHEST_OPEN, 0.8f, 1.0f);
            admin.openInventory(target.getInventory());
            return;
        }
        if (slot == 31) { // View EnderChest
            admin.playSound(admin.getLocation(), Sound.BLOCK_ENDER_CHEST_OPEN, 0.8f, 1.0f);
            admin.openInventory(target.getEnderChest());
            return;
        }
        if (slot == 32) { // Heal & Feed
            target.setHealth(target.getMaxHealth());
            target.setFoodLevel(20);
            target.setFireTicks(0);
            admin.sendMessage(mm.deserialize("<green>✓ <yellow>" + target.getName() + "</yellow> berhasil dipulihkan secara penuh (Heal & Feed)!</green>"));
            admin.playSound(admin.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.8f, 1.5f);
            buildGUI();
            return;
        }
        if (slot == 33) { // Cycle GameMode
            cycleGameMode();
            return;
        }
        if (slot == 34) { // Kick
            target.kick(mm.deserialize("<red><bold>KAMU DI-KICK DARI SERVER</bold></red>\n<gray>Alasan: Keputusan Administrator / Staf.</gray>"));
            admin.sendMessage(mm.deserialize("<red>✓ " + target.getName() + " berhasil di-kick dari server!</red>"));
            admin.playSound(admin.getLocation(), Sound.ENTITY_WITHER_SPAWN, 0.6f, 1.2f);
            if (plugin.getWebBridgeService() != null) {
                plugin.getWebBridgeService().sendAuditLogAsync(
                        admin.getName(), "PUNISHMENT_ACTION", target.getUniqueId().toString(), target.getName(),
                        "ONLINE", "KICKED", "Pemain di-kick via In-Game PlayerInspectorGUI", "SUCCESS"
                );
            }
            new PlayerManagerGUI(plugin, admin).open();
            return;
        }
        if (slot == 35) { // Toggle Vanish
            if (plugin.getVanishManager() != null) {
                boolean nowV = plugin.getVanishManager().toggleVanish(target, false);
                admin.sendMessage(mm.deserialize("<green>✓ Mode vanish untuk <yellow>" + target.getName() + "</yellow> berhasil diubah menjadi: "
                        + (nowV ? "<red><bold>VANISHED</bold></red>" : "<green><bold>VISIBLE</bold></green>") + "!</green>"));
                buildGUI();
            }
            return;
        }
        if (slot == 38) { // BattlePass Quick Control
            if (event.isShiftClick()) {
                int currentTier = BattlePassGivePassGUI.resolvePlayerTier(target.getUniqueId());
                admin.performCommand("abp setlevel " + target.getName() + " " + (currentTier + 1));
                admin.playSound(admin.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.8f, 1.4f);
            } else if (event.isRightClick()) {
                admin.performCommand("abp givepass " + target.getName() + " exsio");
                admin.playSound(admin.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.8f, 1.5f);
            } else {
                admin.performCommand("abp givepass " + target.getName() + " sio");
                admin.playSound(admin.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.8f, 1.3f);
            }
            buildGUI();
            return;
        }

        // Slot 39: Death Coordinates & Admin Teleport
        if (slot == 39) {
            admin.playSound(admin.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.0f);
            admin.closeInventory();
            if (event.isRightClick() || event.isShiftClick()) {
                admin.performCommand("deathcoords tp " + target.getName());
            } else {
                admin.performCommand("deathcoords " + target.getName());
            }
            return;
        }

        // Slot 41: Pose & Emotes Control
        if (slot == 41) {
            admin.playSound(admin.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.0f);
            if (event.isShiftClick() && event.isRightClick()) {
                admin.performCommand("pose stand " + target.getName());
            } else if (event.isShiftClick()) {
                admin.performCommand("pose lay " + target.getName());
            } else if (event.isRightClick()) {
                admin.performCommand("pose crawl " + target.getName());
            } else {
                admin.performCommand("sit " + target.getName());
            }
            buildGUI();
            return;
        }

        // Slot 42: Switch Target Rank
        if (slot == 42) {
            admin.playSound(admin.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
            new AdminRankSwitcherGUI(plugin, admin, target, true).open();
            return;
        }

        // Navigation
        if (slot == 40) {
            admin.playSound(admin.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.0f);
            new PlayerManagerGUI(plugin, admin).open();
            return;
        }
        if (slot == 49) {
            admin.playSound(admin.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.0f);
            new MasterAdminGUI(plugin, admin).open();
        }
    }

    private void toggleMonarch() {
        String pKingdom = plugin.getApi().getPlayerRegionKey(target.getUniqueId());
        if (pKingdom == null || pKingdom.equalsIgnoreCase("NONE")) {
            admin.sendMessage(mm.deserialize("<red>Pemain belum memilih kerajaan!</red>"));
            return;
        }

        String currentKing = plugin.getConfigManager().getKingdomKing(pKingdom);
        boolean isCurrentKing = currentKing != null && currentKing.equalsIgnoreCase(target.getName());

        if (isCurrentKing) {
            plugin.getConfigManager().setKingdomKing(pKingdom, "Belum Ditunjuk");
            plugin.getTitleManager().unequipTitle(target);
            admin.sendMessage(mm.deserialize("<yellow>✓ Status Raja " + pKingdom + " untuk " + target.getName() + " telah dicabut.</yellow>"));
        } else {
            plugin.getConfigManager().setKingdomKing(pKingdom, target.getName());
            String titleId = "raja_" + pKingdom.toLowerCase();
            plugin.getTitleManager().getTitle(titleId).ifPresent(t -> {
                plugin.getTitleManager().equipTitle(target, t);
            });
            Bukkit.broadcast(mm.deserialize(
                    "<#f5c542><bold>Penobatan Raja</bold></#f5c542> <dark_gray>·</dark_gray> <white><bold>"
                    + target.getName() + "</bold></white> <gray>resmi dinobatkan sebagai Raja Kerajaan </gray><#f5c542>" + pKingdom + "</#f5c542><gray>.</gray>"
            ));
            target.showTitle(net.kyori.adventure.title.Title.title(
                    mm.deserialize("<#f5c542><bold>Penobatan Raja</bold></#f5c542>"),
                    mm.deserialize("<gray>Kamu resmi menjadi Raja Kerajaan <#f5c542>" + pKingdom + "</#f5c542>.</gray>"),
                    net.kyori.adventure.title.Title.Times.times(java.time.Duration.ofMillis(300), java.time.Duration.ofMillis(3000), java.time.Duration.ofMillis(800))
            ));
            target.playSound(target.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);
        }
        buildGUI();
    }

    private void cycleGameMode() {
        GameMode next = switch (target.getGameMode()) {
            case SURVIVAL -> GameMode.CREATIVE;
            case CREATIVE -> GameMode.ADVENTURE;
            case ADVENTURE -> GameMode.SPECTATOR;
            case SPECTATOR -> GameMode.SURVIVAL;
        };
        target.setGameMode(next);
        admin.sendMessage(mm.deserialize("<green>✓ GameMode <yellow>" + target.getName() + "</yellow> diubah ke <aqua>" + next.name() + "</aqua>.</green>"));
        admin.playSound(admin.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.3f);
        buildGUI();
    }

    private double getPlayerRupiah(Player p) {
        try {
            Class<?> providerClass = Class.forName("com.apexsions.economy.api.ApexsionsEconomyProvider");
            if ((boolean) providerClass.getMethod("isAvailable").invoke(null)) {
                Object api = providerClass.getMethod("get").invoke(null);
                return (double) api.getClass().getMethod("getBalance", UUID.class, String.class).invoke(api, p.getUniqueId(), "rupiah");
            }
        } catch (Throwable ignored) {}
        if (plugin.getVaultHook().hasEconomy()) {
            return plugin.getVaultHook().getBalance(p);
        }
        return 0.0;
    }

    private double getPlayerDiamond(Player p) {
        try {
            Class<?> providerClass = Class.forName("com.apexsions.economy.api.ApexsionsEconomyProvider");
            if ((boolean) providerClass.getMethod("isAvailable").invoke(null)) {
                Object api = providerClass.getMethod("get").invoke(null);
                return (double) api.getClass().getMethod("getBalance", UUID.class, String.class).invoke(api, p.getUniqueId(), "diamond");
            }
        } catch (Throwable ignored) {}
        return 0.0;
    }

    private void modifyBalance(double delta) {
        double current = getPlayerRupiah(target);
        boolean handled = false;
        try {
            Class<?> providerClass = Class.forName("com.apexsions.economy.api.ApexsionsEconomyProvider");
            if ((boolean) providerClass.getMethod("isAvailable").invoke(null)) {
                Object api = providerClass.getMethod("get").invoke(null);
                if (delta > 0) {
                    api.getClass().getMethod("deposit", UUID.class, String.class, double.class).invoke(api, target.getUniqueId(), "rupiah", delta);
                } else {
                    api.getClass().getMethod("withdraw", UUID.class, String.class, double.class).invoke(api, target.getUniqueId(), "rupiah", Math.abs(delta));
                }
                handled = true;
            }
        } catch (Throwable ignored) {}

        if (!handled && plugin.getVaultHook().hasEconomy()) {
            if (delta > 0) {
                plugin.getVaultHook().deposit(target, delta);
            } else {
                plugin.getVaultHook().withdraw(target, Math.abs(delta));
            }
            handled = true;
        }

        if (handled) {
            if (delta > 0) {
                admin.sendMessage(mm.deserialize("<green>✓ Menambahkan <yellow>Rp " + String.format("%,.0f", delta) + "</yellow> ke " + target.getName() + ".</green>"));
            } else {
                admin.sendMessage(mm.deserialize("<yellow>✓ Mengurangi <red>Rp " + String.format("%,.0f", Math.abs(delta)) + "</red> dari " + target.getName() + ".</yellow>"));
            }
            admin.playSound(admin.getLocation(), Sound.BLOCK_NOTE_BLOCK_BELL, 0.8f, 1.2f);

            if (plugin.getWebBridgeService() != null) {
                plugin.getWebBridgeService().sendAuditLogAsync(
                        admin.getName(), "ECONOMY_ACTION", target.getUniqueId().toString(), target.getName(),
                        "Rp " + String.format(java.util.Locale.ROOT, "%,.0f", current),
                        "Rp " + String.format(java.util.Locale.ROOT, "%,.0f", (current + delta)),
                        "Perubahan saldo via In-Game PlayerInspectorGUI: " + (delta > 0 ? "+" : "") + String.format(java.util.Locale.ROOT, "%,.0f", delta),
                        "SUCCESS"
                );
            }
        } else {
            admin.sendMessage(mm.deserialize("<red>Layanan ekonomi tidak tersedia.</red>"));
        }
        buildGUI();
    }

    private void changeKingdom(String kingdomKey) {
        Region region = plugin.getRegionManager().getRegion(kingdomKey).orElse(null);
        if (region == null) {
            admin.sendMessage(mm.deserialize("<red>Kerajaan " + kingdomKey + " tidak ditemukan!</red>"));
            return;
        }
        String oldK = plugin.getApi().getPlayerRegionKey(target.getUniqueId());
        plugin.getPlayerDataService().updateRegion(target.getUniqueId(), region.getId());
        admin.sendMessage(mm.deserialize("<#f5c542>Kerajaan</#f5c542> <dark_gray>·</dark_gray> <green>Kerajaan <white>" + target.getName() + "</white> diubah menjadi <#f5c542>" + region.getDisplayName() + "</#f5c542>.</green>"));
        target.sendMessage(mm.deserialize("<#f5c542>Kerajaan</#f5c542> <dark_gray>·</dark_gray> <gray>Afiliasi kerajaanmu diatur menjadi <#f5c542>" + region.getDisplayName() + "</#f5c542> oleh administrator.</gray>"));
        admin.playSound(admin.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.8f, 1.2f);

        if (plugin.getWebBridgeService() != null) {
            plugin.getWebBridgeService().sendAuditLogAsync(
                    admin.getName(), "KINGDOM_ACTION", target.getUniqueId().toString(), target.getName(),
                    oldK != null ? oldK : "NONE", region.getKey(), "Perubahan kerajaan via In-Game PlayerInspectorGUI", "SUCCESS"
            );
        }
        buildGUI();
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
