package com.apexsions.fishing.gui.profile;

import com.apexsions.core.api.ApexsionsCoreProvider;
import com.apexsions.fishing.ApexsionsFishing;
import com.apexsions.fishing.gui.BaitShopGUI;
import com.apexsions.fishing.gui.FishGuttingGUI;
import com.apexsions.fishing.gui.FishScalesGUI;
import com.apexsions.fishing.gui.FishSellGUI;
import com.apexsions.fishing.gui.FishingBobberGUI;
import com.apexsions.fishing.gui.FishingBountyGUI;
import com.apexsions.fishing.gui.FishingDeliveryGUI;
import com.apexsions.fishing.gui.FishingGearGUI;
import com.apexsions.fishing.gui.FishingSkillsGUI;
import com.apexsions.fishing.gui.FishingTrapGUI;
import com.apexsions.fishing.gui.FishingVaultGUI;
import com.apexsions.fishing.gui.RodAugmentGUI;
import com.apexsions.fishing.gui.RodShopGUI;
import com.apexsions.fishing.model.BobberCosmetic;
import com.apexsions.fishing.model.PlayerFishingStats;
import com.apexsions.fishing.model.PlayerVaultData;
import com.apexsions.fishing.model.RodAugment;
import com.apexsions.fishing.service.AutoCatchRodManager;
import com.apexsions.fishing.service.FishingDerbyService;
import com.apexsions.fishing.service.FishingSurgeService;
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
import org.bukkit.inventory.meta.SkullMeta;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 54-Slot Ocean-Framed Player Fishing Hub GUI (/fish).
 * Combines PyroFishingPro's symmetrical ocean-gradient frame & RPG progression
 * (Scales, Gutting/Entropy, Socketable Augments) with Apexsions' full 3D fishing ecosystem.
 */
public class FishingProfileGUI implements InventoryHolder {

    private final ApexsionsFishing plugin;
    private final Player player;
    private final boolean viewerHasPack;
    private final Inventory inventory;
    private final MiniMessage mm = MiniMessage.miniMessage();

    // Header
    public static final int SLOT_STATS = 4;

    // Row 2 (19..25): MULAI CEPAT (Pemula)
    public static final int SLOT_GUIDE = 19;
    public static final int SLOT_ROD_SHOP = 20;
    public static final int SLOT_BAIT = 21;
    public static final int SLOT_SELL = 22;
    public static final int SLOT_FISHING_AREA = 23;
    public static final int SLOT_JOURNAL = 24;
    public static final int SLOT_VAULT = 25;

    // Row 3 (28..34): UPGRADE & HARIAN
    public static final int SLOT_GUTTING = 28;
    public static final int SLOT_SKILLS = 29;
    public static final int SLOT_AUGMENTS = 30;
    public static final int SLOT_SCALES = 31;
    public static final int SLOT_DELIVERY = 32;
    public static final int SLOT_BOUNTIES = 33;
    public static final int SLOT_LIVE_EVENT = 34;

    // Row 4 (37..43): KOLEKSI, ENDGAME & OTOMATISASI
    public static final int SLOT_BOBBERS = 37;
    public static final int SLOT_GEAR = 38;
    public static final int SLOT_TRAPS = 39;
    public static final int SLOT_TOTEM_GUIDE = 40;
    public static final int SLOT_AUTO_TOGGLE = 41;
    public static final int SLOT_AUTO_TRASH = 42;
    public static final int SLOT_AUTO_SELL = 43;

    // Footer
    public static final int SLOT_KIOSK = 48;
    public static final int SLOT_CLOSE = 49;

    /**
     * Canonical 2x7 primary hub module layout (MULAI + UPGRADE rows, 14 symmetrical slots, distinct icons).
     */
    public static @NotNull Map<Integer, Material> getHubModuleLayout() {
        Map<Integer, Material> map = new LinkedHashMap<>();
        map.put(SLOT_GUIDE, Material.KNOWLEDGE_BOOK);
        map.put(SLOT_ROD_SHOP, Material.FISHING_ROD);
        map.put(SLOT_BAIT, Material.GLOW_BERRIES);
        map.put(SLOT_SELL, Material.COD);
        map.put(SLOT_FISHING_AREA, Material.COMPASS);
        map.put(SLOT_JOURNAL, Material.WRITABLE_BOOK);
        map.put(SLOT_VAULT, Material.ENDER_CHEST);

        map.put(SLOT_GUTTING, Material.GLISTERING_MELON_SLICE);
        map.put(SLOT_SKILLS, Material.AMETHYST_CLUSTER);
        map.put(SLOT_AUGMENTS, Material.AMETHYST_SHARD);
        map.put(SLOT_SCALES, Material.ANVIL);
        map.put(SLOT_DELIVERY, Material.GOLD_BLOCK);
        map.put(SLOT_BOUNTIES, Material.PAPER);
        map.put(SLOT_LIVE_EVENT, Material.NETHER_STAR);
        return map;
    }

    /** Full 21-slot progressive hub layout across Rows 2..4 (MULAI / UPGRADE / ENDGAME). */
    public static @NotNull List<Integer> getAllHubSlots() {
        return List.of(
                SLOT_GUIDE, SLOT_ROD_SHOP, SLOT_BAIT, SLOT_SELL, SLOT_FISHING_AREA, SLOT_JOURNAL, SLOT_VAULT,
                SLOT_GUTTING, SLOT_SKILLS, SLOT_AUGMENTS, SLOT_SCALES, SLOT_DELIVERY, SLOT_BOUNTIES, SLOT_LIVE_EVENT,
                SLOT_BOBBERS, SLOT_GEAR, SLOT_TRAPS, SLOT_TOTEM_GUIDE, SLOT_AUTO_TOGGLE, SLOT_AUTO_TRASH, SLOT_AUTO_SELL
        );
    }

    public FishingProfileGUI(@NotNull ApexsionsFishing plugin, @NotNull Player player) {
        this.plugin = plugin;
        this.player = player;
        this.viewerHasPack = resolveHasPack(player);
        this.inventory = Bukkit.createInventory(
                this,
                54,
                resolveTitle(player, viewerHasPack)
        );
        render();
    }

    private static boolean resolveHasPack(@NotNull Player player) {
        try {
            var api = ApexsionsCoreProvider.get();
            return api != null && api.hasCustomResourcePack(player.getUniqueId());
        } catch (Throwable ignored) {
            return false;
        }
    }

    private Component resolveTitle(@NotNull Player player, boolean hasPack) {
        String fallback = "<#1e293b><bold>Apexsions · Hub Memancing</bold></#1e293b>";
        if (hasPack) {
            try {
                var api = ApexsionsCoreProvider.get();
                if (api != null) return api.buildPaintedMenuTitle("fish_hub", fallback, player.getUniqueId());
            } catch (Throwable ignored) {}
        }
        return mm.deserialize(fallback);
    }

    private ItemStack createFrameFiller(@NotNull Material fallbackGlass) {
        if (viewerHasPack) {
            try {
                var api = ApexsionsCoreProvider.get();
                if (api != null) return api.createMenuFiller(player.getUniqueId(), fallbackGlass);
            } catch (Throwable ignored) {}
        }
        return createGuiItem(fallbackGlass, " ", List.of());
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

        // 4-layer ocean gradient border (Bedrock) or invisible painted-frame fillers (Java RP U+E450)
        ItemStack blackGlass = createFrameFiller(Material.BLACK_STAINED_GLASS_PANE);
        ItemStack blueGlass = createFrameFiller(Material.BLUE_STAINED_GLASS_PANE);
        ItemStack lightBlueGlass = createFrameFiller(Material.LIGHT_BLUE_STAINED_GLASS_PANE);
        ItemStack cyanGlass = createFrameFiller(Material.CYAN_STAINED_GLASS_PANE);

        for (int i = 0; i < 54; i++) {
            inventory.setItem(i, cyanGlass);
        }
        for (int s : new int[]{0, 2, 6, 8, 45, 47, 51, 53}) {
            inventory.setItem(s, blackGlass);
        }
        for (int s : new int[]{1, 7, 9, 17, 18, 26, 27, 35, 36, 44, 46, 52}) {
            inventory.setItem(s, blueGlass);
        }
        for (int s : new int[]{3, 5, 10, 16, 37, 43, 48, 50}) {
            inventory.setItem(s, lightBlueGlass);
        }

        PlayerFishingStats stats = plugin.getVaultStorageManager().getStats(player.getUniqueId());
        PlayerVaultData vaultData = plugin.getVaultStorageManager().getVaultData(player.getUniqueId());
        int maxPages = plugin.getMaxVaultPages();
        int rank = plugin.getVaultStorageManager().getTopAnglerRank(player.getUniqueId());
        ItemStack heldRod = player.getInventory().getItemInMainHand();
        List<RodAugment> heldAugments = heldRod.getType() == Material.FISHING_ROD
                ? plugin.getRodManager().getRodAugments(heldRod)
                : List.of();

        // Slot 4: Player Angler Profile Head
        ItemStack skull = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta sMeta = (SkullMeta) skull.getItemMeta();
        if (sMeta != null) {
            sMeta.setOwningPlayer(player);
            sMeta.displayName(mm.deserialize(
                    "<!i><#f5c542><bold>Profil Nelayan: <player></bold></#f5c542>",
                    Placeholder.unparsed("player", player.getName())
            ));
            List<Component> lore = new ArrayList<>();
            lore.add(Component.empty());
            lore.add(mm.deserialize("<!i><gray>Total tangkapan:</gray> <white><bold>" + String.format("%,d", stats.getTotalFishCaught()) + " ekor</bold></white>"));
            lore.add(mm.deserialize("<!i><gray>Total bobot:</gray> <gold><bold>" + String.format(Locale.US, "%.2f", stats.getTotalWeightCaught()) + " kg</bold></gold>"));
            lore.add(mm.deserialize("<!i><gray>Tangkapan terberat:</gray> <aqua><bold>"
                    + String.format(Locale.US, "%.2f", stats.getHeaviestFishWeight()) + " kg</bold></aqua> <gray>(</gray>")
                    .append(mm.deserialize(stats.getHeaviestFishName()))
                    .append(mm.deserialize("<gray>)</gray>")));
            lore.add(mm.deserialize("<!i><gray>Tangkapan Secret:</gray> <light_purple><bold>" + stats.getSecretCatches() + " Ekor</bold></light_purple>"));
            lore.add(mm.deserialize("<!i><gray>Peringkat Top Angler:</gray> <yellow><bold>" + (rank > 0 ? "#" + rank : "Belum Masuk") + "</bold></yellow>"));
            lore.add(Component.empty());
            lore.add(mm.deserialize("<!i><gray>Saldo Entropy:</gray> <light_purple><bold>" + String.format("%,d", stats.getEntropy()) + " Entropy</bold></light_purple>"));
            lore.add(mm.deserialize("<!i><gray>Kuota Umpan:</gray> <gold><bold>" + String.format("%,d", stats.getVirtualBait()) + " kuota</bold></gold>"));
            lore.add(mm.deserialize("<!i><gray>Brankas Vault:</gray> <green><bold>" + Math.min(vaultData.getUnlockedPages(), maxPages)
                    + " / " + maxPages + " halaman</bold></green>"));
            if (!heldAugments.isEmpty()) {
                lore.add(mm.deserialize("<!i><gray>Augment Joran Aktif:</gray> <aqua>" + heldAugments.size() + "/" + RodAugment.MAX_SLOTS_PER_ROD + "</aqua>"));
            }
            if (stats.getComboStreak() > 0) {
                lore.add(mm.deserialize("<!i><gray>Streak Manual:</gray> <gold><bold>" + stats.getComboStreak() + "x</bold></gold>"));
            }
            if (stats.getPityCounter() >= 10) {
                lore.add(mm.deserialize("<!i><gray>Pity Rare+:</gray> <light_purple>" + stats.getPityCounter() + " tangkapan</light_purple>"));
            }
            sMeta.lore(lore);
            skull.setItemMeta(sMeta);
        }
        inventory.setItem(SLOT_STATS, skull);

        // --- Row 2 (19..25): MULAI CEPAT ---
        inventory.setItem(SLOT_GUIDE, createGuiItem(Material.KNOWLEDGE_BOOK,
                "<#f5c542><bold>Panduan Interaktif</bold></#f5c542>",
                List.of(
                        "<gray>Bingung dengan banyaknya fitur? Buka panduan</gray>",
                        "<gray>ringkas 4 bab + <aqua>Codex Visual Web</aqua> 48 ikan!</gray>",
                        "",
                        "<yellow>▸ Klik untuk buka (/fish guide)</yellow>"
                )));

        inventory.setItem(SLOT_ROD_SHOP, createGuiItem(Material.FISHING_ROD,
                "<#38bdf8><bold>Toko Joran</bold></#38bdf8>",
                List.of(
                        "<gray>Beli 15 koleksi joran resmi dengan</gray>",
                        "<gray>pembayaran Rupiah atau Diamond.</gray>",
                        "",
                        "<yellow>▸ Klik untuk buka Toko Joran (/fish shop)</yellow>"
                ), 1001));

        inventory.setItem(SLOT_SELL, createGuiItem(Material.COD,
                "<gold><bold>Pasar Jual Ikan</bold></gold>",
                List.of(
                        "<gray>Jual hasil tangkapan ikan segar</gray>",
                        "<gray>untuk mendapatkan Rupiah instan.</gray>",
                        "",
                        "<yellow>▸ Klik untuk buka Meja Jual (/fish sell)</yellow>"
                ), 3001));

        inventory.setItem(SLOT_SCALES, createGuiItem(Material.ANVIL,
                "<#f59e0b><bold>Timbangan Ikan (Scales)</bold></#f59e0b>",
                List.of(
                        "<gray>Taruhkan bobot & harga 1 ikan di 4 tingkat</gray>",
                        "<gray>risiko (<green>Rendah</green> hingga <red>Ekstrem x4.0</red>)!</gray>",
                        "<dark_gray>Setiap ikan hanya bisa ditimbang 1 kali.</dark_gray>",
                        "",
                        "<yellow>▸ Klik untuk buka Timbangan (/fish scales)</yellow>"
                )));

        inventory.setItem(SLOT_GUTTING, createGuiItem(Material.GLISTERING_MELON_SLICE,
                "<light_purple><bold>Stasiun Potong (Entropy)</bold></light_purple>",
                List.of(
                        "<gray>Ubah ikan segar menjadi mata uang</gray>",
                        "<light_purple>Entropy</light_purple> <gray>untuk memasang Augment joran.</gray>",
                        "",
                        "<gray>Saldo Anda:</gray> <light_purple><bold>" + String.format("%,d", stats.getEntropy()) + " Entropy</bold></light_purple>",
                        "",
                        "<yellow>▸ Klik untuk buka Stasiun Potong (/fish gut)</yellow>"
                )));

        inventory.setItem(SLOT_AUGMENTS, createGuiItem(Material.AMETHYST_SHARD,
                "<#a855f7><bold>Meja Augment Joran</bold></#a855f7>",
                List.of(
                        "<gray>Pasang hingga <white>3 batu Augment RPG</white> ke joran:</gray>",
                        "<gray>Solar Rage, Storm, Hot Spot, Master Angler, dll.</gray>",
                        "",
                        "<gray>Joran di Tangan:</gray> <aqua>" + (heldRod.getType() == Material.FISHING_ROD
                                ? heldAugments.size() + " / " + RodAugment.MAX_SLOTS_PER_ROD + " slot terisi"
                                : "Belum memegang joran") + "</aqua>",
                        "",
                        "<yellow>▸ Klik untuk buka Workbench (/fish augment)</yellow>"
                )));

        inventory.setItem(SLOT_VAULT, createGuiItem(Material.ENDER_CHEST,
                "<gold><bold>Brankas Memancing</bold></gold>",
                List.of(
                        "<gray>Simpan ikan dan hasil tangkapan</gray>",
                        "<gray>di penyimpanan multi-halaman Anda.</gray>",
                        "",
                        "<gray>Terbuka:</gray> <green>" + Math.min(vaultData.getUnlockedPages(), maxPages)
                                + " / " + maxPages + " halaman</green>",
                        "",
                        "<yellow>▸ Klik untuk buka Brankas (/vault)</yellow>"
                )));

        inventory.setItem(SLOT_JOURNAL, createGuiItem(Material.WRITABLE_BOOK,
                "<dark_aqua><bold>Jurnal Ikan (Fish-o-pedia)</bold></dark_aqua>",
                List.of(
                        "<gray>Lihat 48 spesies ikan (Air, Lava & Void),</gray>",
                        "<gray>rekor pribadi, jadwal cuaca, dan harga dasar.</gray>",
                        "",
                        "<gray>Ditemukan:</gray> <aqua>" + stats.getPersonalBestPerSpecies().size()
                                + " / " + plugin.getLootGenerator().getFishTable().size() + " spesies</aqua>",
                        "",
                        "<yellow>▸ Klik untuk buka Jurnal (/fish journal)</yellow>"
                )));

        // --- Row 3 (28..34): Events, Cosmetics, Navigation & Auto-Fish ---
        int completedBounties = 0;
        int totalBounties = 0;
        if (plugin.getBountyService() != null) {
            var bounties = plugin.getBountyService().getTodayBounties();
            totalBounties = bounties.size();
            for (var b : bounties) {
                if (stats.hasClaimedBounty(b.claimKey())) completedBounties++;
            }
        }
        inventory.setItem(SLOT_BOUNTIES, createGuiItem(Material.PAPER,
                "<gold><bold>Pesanan Ikan Harian</bold></gold>",
                List.of(
                        "<gray>Setor ikan pesanan untuk hadiah</gray>",
                        "<gold>Rupiah ~2.8x</gold>, <aqua>Core XP</aqua>, <gray>&</gray> <yellow>Umpan</yellow>.",
                        "",
                        "<gray>Progres hari ini:</gray> <green><bold>" + completedBounties + " / " + totalBounties + " selesai</bold></green>",
                        "",
                        "<yellow>▸ Klik untuk buka Pesanan (/fish bounty)</yellow>"
                )));

        inventory.setItem(SLOT_BAIT, createGuiItem(Material.GLOW_BERRIES,
                "<gold><bold>Toko Kuota Umpan</bold></gold>",
                List.of(
                        "<gray>Beli kuota umpan virtual untuk Auto-Catch.</gray>",
                        "",
                        "<gray>Saldo umpan:</gray> <gold><bold>" + String.format("%,d", stats.getVirtualBait()) + " kuota</bold></gold>",
                        "",
                        "<yellow>▸ Klik untuk buka Toko Umpan (/fish bait)</yellow>"
                ), 2002));

        String selBobber = stats.getSelectedBobber();
        BobberCosmetic activeBobber = (selBobber != null && !selBobber.equalsIgnoreCase(BobberCosmetic.MODE_AUTO))
                ? BobberCosmetic.fromId(selBobber)
                : null;
        String bobberLbl = activeBobber != null ? activeBobber.getDisplayName() : "<gold>Otomatis (Ikut Joran)</gold>";
        inventory.setItem(SLOT_BOBBERS, createGuiItem(
                BobberCosmetic.ITEM_MATERIAL,
                "<light_purple><bold>Koleksi Pelampung</bold></light_purple>",
                List.of(
                        "<gray>Ubah tampilan pelampung secara terpisah</gray>",
                        "<gray>(Black Hole, Duck, Sakura Lantern, Crown, dll)!</gray>",
                        "",
                        "<gray>Aktif:</gray> " + bobberLbl,
                        "",
                        "<yellow>▸ Klik untuk buka Lemari (/fish bobber)</yellow>"
                ),
                activeBobber != null ? activeBobber.getCustomModelData() : BobberCosmetic.BLACK_HOLE.getCustomModelData()));

        FishingSurgeService surge = plugin.getSurgeService();
        FishingDerbyService derby = plugin.getDerbyService();
        boolean surgeOn = surge != null && surge.isActive();
        boolean derbyOn = derby != null && derby.isActive();
        inventory.setItem(SLOT_LIVE_EVENT, createGuiItem(
                (surgeOn || derbyOn) ? Material.NETHER_STAR : Material.CLOCK,
                "<#38bdf8><bold>Event Surge & Derby</bold></#38bdf8>",
                List.of(
                        "<gray>Global Fishing Surge:</gray> "
                                + (surgeOn ? "<aqua><bold>AKTIF (" + formatMinSec(surge.getRemainingSeconds()) + ")</bold></aqua>" : "<dark_gray>Belum aktif</dark_gray>"),
                        "<gray>Turnamen Derby:</gray> "
                                + (derbyOn ? "<gold><bold>AKTIF (" + formatMinSec(derby.getRemainingSeconds()) + ")</bold></gold>" : "<dark_gray>Belum aktif</dark_gray>"),
                        "",
                        "<gray>Surge memberi <green>2x Luck</green>, <gold>1.5x Bobot</gold>, <light_purple>1.5x Buku</light_purple>.</gray>",
                        "",
                        "<yellow>▸ Klik Kiri: Cek Derby (/fish derby)</yellow>",
                        "<gold>▸ Klik Kanan: Top Angler (/fish top)</gold>"
                )));

        var areaLoc = plugin.getFishingAreaLocation();
        boolean boostOn = plugin.getConfig().getBoolean("fishing-area.boost.enabled", true);
        double boostRate = plugin.getConfig().getDouble("fishing-area.boost.rate-multiplier", 1.35);
        double boostRarity = plugin.getConfig().getDouble("fishing-area.boost.rarity-multiplier", 1.50);
        inventory.setItem(SLOT_FISHING_AREA, createGuiItem(Material.COMPASS,
                "<#38bdf8><bold>Teleport ke Fishing Area</bold></#38bdf8>",
                areaLoc != null && areaLoc.getWorld() != null
                        ? List.of(
                                "<gray>Berpindah langsung ke area memancing resmi.</gray>",
                                "<gray>Lokasi:</gray> <white>" + areaLoc.getWorld().getName()
                                        + " (" + areaLoc.getBlockX() + ", " + areaLoc.getBlockY() + ", " + areaLoc.getBlockZ() + ")</white>",
                                boostOn
                                        ? "<gray>Boost Kolam:</gray> <green>Rate x" + boostRate + "</green> <dark_gray>·</dark_gray> <gold>Rarity x" + boostRarity + "</gold> <dark_gray>+ Aura</dark_gray>"
                                        : "<gray>Boost Kolam:</gray> <dark_gray>Nonaktif</dark_gray>",
                                "",
                                "<yellow>▸ Klik untuk teleport (/fishingarea)</yellow>"
                        )
                        : List.of(
                                "<gray>Lokasi Fishing Area belum diatur Admin.</gray>",
                                "",
                                "<gray>Gunakan perintah <white>/fishingarea</white></gray>"
                        )));

        boolean autoOn = stats.isAutoFishingEnabled();
        String hybridTier = AutoCatchRodManager.resolveAutofishTierSummary(player);
        int baitSavePct = (int) Math.round(AutoCatchRodManager.resolveBaitSaveChance(player) * 100);
        int speedPct = (int) Math.round(AutoCatchRodManager.resolveAutofishSpeedBonus(player) * 100);
        inventory.setItem(SLOT_AUTO_TOGGLE, createGuiItem(
                autoOn ? Material.LIME_DYE : Material.GRAY_DYE,
                "<#38bdf8><bold>Auto-Catch: " + (autoOn ? "<green>AKTIF</green>" : "<red>NONAKTIF</red>") + "</bold></#38bdf8>",
                List.of(
                        "<gray>Akses Hybrid:</gray> <gold>" + hybridTier + "</gold>",
                        "<gray>Bonus Rank:</gray> <green>Hemat Umpan " + baitSavePct + "%</green> <dark_gray>·</dark_gray> <aqua>Cepat AFK +" + speedPct + "%</aqua>",
                        "<gray>Saat nonaktif, joran memakai 3 Minigame Pixel-Art!</gray>",
                        "",
                        "<yellow>▸ Klik untuk ganti status (/autofish)</yellow>"
                )));

        // --- Row 4 (Slots 37..43): V5.9 RPG Stations + Automation Perks ---
        inventory.setItem(SLOT_SKILLS, createGuiItem(Material.AMETHYST_CLUSTER,
                "<light_purple><bold>Skill Pasif Entropy</bold></light_purple>",
                List.of(
                        "<gray>Tingkatkan 6 skill permanen menggunakan</gray>",
                        "<light_purple>Entropy</light_purple> <gray>(XP, Luck, Bobot, Harga, dll).</gray>",
                        "",
                        "<gray>Total Level:</gray> <aqua>" + stats.getTotalSkillLevels() + " / " + (com.apexsions.fishing.model.FishingSkill.values().length * 5) + "</aqua>",
                        "<yellow>▸ Klik untuk buka (/fish skills)</yellow>"
                )));

        inventory.setItem(SLOT_DELIVERY, createGuiItem(Material.GOLD_BLOCK,
                "<gold><bold>Primadona 1.5x & Kontrak</bold></gold>",
                List.of(
                        "<gray>Cek 2 ikan <gold>Primadona 1.5x</gold> dan 3</gray>",
                        "<gray>kontrak pengiriman yang berotasi 6 jam.</gray>",
                        "",
                        "<yellow>▸ Klik untuk buka (/fish delivery)</yellow>"
                )));

        inventory.setItem(SLOT_GEAR, createGuiItem(Material.HEART_OF_THE_SEA,
                "<#38bdf8><bold>Gear, Radar & Set Angler</bold></#38bdf8>",
                List.of(
                        "<gray>Beli <aqua>Fishfinder Radar</aqua>, <gold>Perangkap Ikan</gold>,</gray>",
                        "<gray>dan 4 pcs <aqua>Armor Nelayan Aether</aqua>.</gray>",
                        "",
                        "<yellow>▸ Klik untuk buka (/fish gear)</yellow>"
                )));

        inventory.setItem(SLOT_TRAPS, createGuiItem(Material.BARREL,
                "<#f59e0b><bold>Perangkap Ikan (0-Lag)</bold></#f59e0b>",
                List.of(
                        "<gray>Kelola & panen perangkap pasif di Air/Lava.</gray>",
                        "<gray>Terpasang:</gray> <yellow>" + stats.getTraps().size() + " unit</yellow>",
                        "",
                        "<yellow>▸ Klik untuk buka (/fish trap)</yellow>"
                ), com.apexsions.fishing.service.FishTrapService.TRAP_CMD));

        inventory.setItem(SLOT_TOTEM_GUIDE, createGuiItem(Material.SEA_LANTERN,
                "<gold><bold>Panduan Fishing Totem</bold></gold>",
                List.of(
                        "<gray>Lihat struktur 3 blok vertikal untuk</gray>",
                        "<gray>aura Luck & Bobot 15 menit (radius 16m).</gray>",
                        "",
                        "<yellow>▸ Klik untuk buka dialog (/fish totem)</yellow>"
                )));

        boolean trashOn = stats.isAutoTrashJunk();
        inventory.setItem(SLOT_AUTO_TRASH, createGuiItem(
                trashOn ? Material.HOPPER : Material.COMPOSTER,
                "<#38bdf8><bold>Auto-Buang Sampah: " + (trashOn ? "<green>AKTIF</green>" : "<red>NONAKTIF</red>") + "</bold></#38bdf8>",
                List.of(
                        "<gray>Buang otomatis sampah perairan agar tidak</gray>",
                        "<gray>memenuhi tas & Fishing Vault Anda.</gray>",
                        "",
                        "<gray>Akses:</gray> <green>Gratis F2P</green> <dark_gray>·</dark_gray> <yellow>/fish trash</yellow>",
                        "<yellow>▸ Klik untuk ganti status</yellow>"
                )));

        boolean canAutoSell = plugin.getAfkFishingService().canAutoSellOverflow(player);
        boolean autoSellOn = stats.isAutoSellOverflow();
        inventory.setItem(SLOT_AUTO_SELL, createGuiItem(
                !canAutoSell ? Material.IRON_BARS : (autoSellOn ? Material.GOLD_INGOT : Material.RAW_GOLD),
                "<gold><bold>Auto-Sell saat Penuh: "
                        + (!canAutoSell ? "<red>TERKUNCI</red>" : (autoSellOn ? "<green>AKTIF</green>" : "<gray>NONAKTIF</gray>"))
                        + "</bold></gold>",
                !canAutoSell
                        ? List.of(
                                "<gray>Jual otomatis ikan ke Rupiah saat Tas & Vault penuh.</gray>",
                                "<gray>Ikan <gold>Legendary</gold> & <#f43f5e>Secret</#f43f5e> tetap dilindungi.</gray>",
                                "",
                                "<gray>Syarat Rank:</gray> <#f59e0b><bold>Sovereign+</bold></#f59e0b>"
                        )
                        : List.of(
                                "<gray>Jual otomatis ikan ke Rupiah saat Tas & Vault penuh.</gray>",
                                "<gray>Ikan <gold>Legendary</gold> & <#f43f5e>Secret</#f43f5e> tetap dilindungi!</gray>",
                                "",
                                "<yellow>▸ Klik untuk ganti status (/fish autosell)</yellow>"
                        )));

        // Footer
        inventory.setItem(SLOT_KIOSK, createGuiItem(Material.ITEM_FRAME,
                "<#f5c542><bold>Kios Dermaga</bold></#f5c542>",
                List.of(
                        "<gray>Buka kios layar interaktif langsung</gray>",
                        "<gray>di depan Anda untuk beli joran,</gray>",
                        "<gray>umpan, pelampung, & jual ikan.</gray>",
                        "",
                        "<yellow>▸ Klik untuk membuka (/fish kiosk)</yellow>"
                )));
        inventory.setItem(SLOT_CLOSE, createGuiItem(Material.BARRIER,
                "<red><bold>Tutup Hub Memancing</bold></red>",
                List.of("<gray>Klik untuk keluar.</gray>")));
    }

    public void handleClick(@NotNull InventoryClickEvent event) {
        event.setCancelled(true);
        int slot = event.getRawSlot();

        switch (slot) {
            case SLOT_GUIDE -> {
                if (plugin.getGuideService() != null) {
                    plugin.getGuideService().openGuideMenu(player);
                }
                player.playSound(player.getLocation(), Sound.ITEM_BOOK_PAGE_TURN, 1.0f, 1.05f);
            }
            case SLOT_ROD_SHOP -> {
                new RodShopGUI(plugin, player).open();
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
            }
            case SLOT_SELL -> {
                new FishSellGUI(plugin, player).open();
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
            }
            case SLOT_SCALES -> {
                new FishScalesGUI(plugin, player).open();
                player.playSound(player.getLocation(), Sound.BLOCK_ANVIL_PLACE, 0.7f, 1.3f);
            }
            case SLOT_GUTTING -> {
                new FishGuttingGUI(plugin, player).open();
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.15f);
            }
            case SLOT_AUGMENTS -> {
                new RodAugmentGUI(plugin, player).open();
                player.playSound(player.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.8f, 1.2f);
            }
            case SLOT_VAULT -> {
                if (!player.hasPermission("apexsions.fishing.vault")) {
                    player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
                    player.sendMessage(plugin.configMessage("no-permission", "<red>Anda tidak memiliki izin untuk menjalankan perintah ini.</red>"));
                    return;
                }
                if (new FishingVaultGUI(plugin, player).open()) {
                    player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
                }
            }
            case SLOT_JOURNAL -> {
                new FishingJournalGUI(plugin, player).open();
                player.playSound(player.getLocation(), Sound.ITEM_BOOK_PAGE_TURN, 1.0f, 1.0f);
            }
            case SLOT_BOUNTIES -> {
                new FishingBountyGUI(plugin, player).open();
                player.playSound(player.getLocation(), Sound.ITEM_BOOK_PAGE_TURN, 1.0f, 1.0f);
            }
            case SLOT_BAIT -> {
                new BaitShopGUI(plugin, player).open();
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
            }
            case SLOT_BOBBERS -> {
                new FishingBobberGUI(plugin, player).open();
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.2f);
            }
            case SLOT_LIVE_EVENT -> {
                if (event.isRightClick()) {
                    new FishingLeaderboardGUI(plugin, player).open();
                    player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
                } else {
                    player.closeInventory();
                    player.performCommand("fish derby");
                }
            }
            case SLOT_FISHING_AREA -> {
                player.closeInventory();
                plugin.teleportToFishingArea(player);
            }
            case SLOT_AUTO_TOGGLE -> {
                boolean next = plugin.getAfkFishingService().toggleAutoFishing(player);
                player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1.0f, next ? 1.4f : 0.8f);
                player.sendMessage(plugin.prefixedMessage("<gray>Mode Auto-Catch memancing sekarang:</gray> "
                        + (next ? "<green><bold>AKTIF</bold></green>" : "<red><bold>NONAKTIF (Mode Manual Pixel-Art)</bold></red>")));
                render();
            }
            case SLOT_SKILLS -> {
                new FishingSkillsGUI(plugin, player).open();
                player.playSound(player.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.85f, 1.25f);
            }
            case SLOT_DELIVERY -> {
                new FishingDeliveryGUI(plugin, player).open();
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.1f);
            }
            case SLOT_GEAR -> {
                new FishingGearGUI(plugin, player).open();
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.1f);
            }
            case SLOT_TRAPS -> {
                new FishingTrapGUI(plugin, player).open();
                player.playSound(player.getLocation(), Sound.BLOCK_BARREL_OPEN, 0.8f, 1.1f);
            }
            case SLOT_TOTEM_GUIDE -> {
                if (plugin.getGuideService() != null) {
                    plugin.getGuideService().openChapter(player, 4);
                } else if (plugin.getTotemService() != null) {
                    plugin.getTotemService().showTotemGuideDialog(player);
                }
            }
            case SLOT_AUTO_TRASH -> {
                boolean next = plugin.getAfkFishingService().toggleAutoTrashJunk(player);
                player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1.0f, next ? 1.4f : 0.8f);
                player.sendMessage(plugin.prefixedMessage("<gray>Auto-Buang Sampah sekarang:</gray> "
                        + (next ? "<green><bold>AKTIF</bold></green>" : "<red><bold>NONAKTIF</bold></red>")));
                render();
            }
            case SLOT_AUTO_SELL -> {
                if (!plugin.getAfkFishingService().canAutoSellOverflow(player)) {
                    player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
                    player.sendMessage(plugin.prefixedMessage("<red>Fitur Auto-Sell saat Penuh khusus Rank <#f59e0b><bold>Sovereign+</bold></#f59e0b>.</red>"));
                    return;
                }
                boolean next = plugin.getAfkFishingService().toggleAutoSellOverflow(player);
                player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1.0f, next ? 1.4f : 0.8f);
                player.sendMessage(plugin.prefixedMessage("<gray>Auto-Sell saat Penuh sekarang:</gray> "
                        + (next ? "<green><bold>AKTIF</bold></green> <gray>(Legendary/Secret tetap dilindungi)</gray>" : "<red><bold>NONAKTIF</bold></red>")));
                render();
            }
            case SLOT_KIOSK -> {
                player.closeInventory();
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.15f);
                Bukkit.getScheduler().runTask(plugin, () -> player.performCommand("fish kiosk"));
            }
            case SLOT_CLOSE -> {
                player.closeInventory();
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, 1.0f);
            }
            default -> {}
        }
    }

    private static String formatMinSec(long seconds) {
        return String.format("%02d:%02d", Math.max(0L, seconds) / 60L, Math.max(0L, seconds) % 60L);
    }

    private ItemStack createGuiItem(Material mat, String name, List<String> lore) {
        return createGuiItem(mat, name, lore, 0);
    }

    private ItemStack createGuiItem(Material mat, String name, List<String> lore, int customModelData) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(mm.deserialize("<!i>" + name));
            if (customModelData > 0) {
                meta.setCustomModelData(customModelData);
            }
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_UNBREAKABLE, ItemFlag.HIDE_ENCHANTS);
            List<Component> compLore = new ArrayList<>();
            for (String l : lore) {
                compLore.add(l.isEmpty() ? Component.empty() : mm.deserialize("<!i>" + l));
            }
            meta.lore(compLore);
            item.setItemMeta(meta);
        }
        return item;
    }
}
