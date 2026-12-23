package com.apexsions.fishing.service;

import com.apexsions.core.api.ApexsionsCoreProvider;
import com.apexsions.core.kiosk.KioskBoardSpec;
import com.apexsions.core.kiosk.KioskBoardSpec.KioskCard;
import com.apexsions.core.kiosk.KioskBoardSpec.KioskProvider;
import com.apexsions.core.kiosk.KioskBoardSpec.KioskSessionState;
import com.apexsions.core.kiosk.KioskBoardSpec.KioskTab;
import com.apexsions.core.kiosk.KioskBoardSpec.KioskView;
import com.apexsions.economy.api.ApexsionsEconomyAPI;
import com.apexsions.economy.api.ApexsionsEconomyProvider;
import com.apexsions.fishing.ApexsionsFishing;
import com.apexsions.fishing.gui.FishSellGUI;
import com.apexsions.fishing.gui.FishingDeliveryGUI;
import com.apexsions.fishing.gui.FishingVaultGUI;
import com.apexsions.fishing.gui.RodShopGUI;
import com.apexsions.fishing.gui.profile.FishingProfileGUI;
import com.apexsions.fishing.model.BobberCosmetic;
import com.apexsions.fishing.model.FishingRodData;
import com.apexsions.fishing.model.PlayerFishingStats;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Dock Fishing Kiosk implementation plugged into ApexsionsCore WorldKioskEngine SPI (/fish kiosk).
 * Zero PacketEvents imports; delegates rendering, hitboxes, and per-player virtual frames to Core.
 */
public final class FishingKioskProvider implements KioskProvider {

    public static final String KIOSK_ID = "fishing_dock";
    public static final String TAB_RODS = "rods";
    public static final String TAB_BAIT = "bait";
    public static final String TAB_BOBBERS = "bobbers";
    public static final String TAB_MARKET = "market";
    public static final int PAGE_SIZE = 6;

    private static final long PRICE_CHUM_LUCKY = 8_500L;
    private static final long PRICE_CHUM_FRENZY = 14_000L;
    private static final long PRICE_CHUM_ABYSSAL = 18_000L;
    private static final Pattern MM_TAG = Pattern.compile("<[^>]+>");

    private final ApexsionsFishing plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public FishingKioskProvider(@NotNull ApexsionsFishing plugin) {
        this.plugin = plugin;
    }

    /** Pure canonical tab list (unit-testable without CraftServer). */
    public static @NotNull List<KioskTab> createDefaultTabs() {
        return List.of(
                new KioskTab(TAB_RODS, "JORAN", 0x38BDF8),
                new KioskTab(TAB_BAIT, "UMPAN & CHUM", 0x22C55E),
                new KioskTab(TAB_BOBBERS, "PELAMPUNG", 0xC084FC),
                new KioskTab(TAB_MARKET, "PASAR IKAN", 0xF5C542)
        );
    }

    @Override
    public @NotNull String getKioskId() {
        return KIOSK_ID;
    }

    @Override
    public @NotNull KioskView buildView(@NotNull Player player, @NotNull KioskSessionState state) {
        List<KioskTab> tabs = createDefaultTabs();
        String rawTab = state.getActiveTabId();
        boolean validTab = !rawTab.isBlank() && tabs.stream().anyMatch(t -> t.id().equals(rawTab));
        String activeTab = validTab ? rawTab : TAB_RODS;
        if (!validTab) {
            state.setActiveTabId(activeTab);
        }

        List<KioskCard> allCards = switch (activeTab) {
            case TAB_BAIT -> buildBaitCards(player);
            case TAB_BOBBERS -> buildBobberCards(player);
            case TAB_MARKET -> buildMarketCards(player);
            default -> buildRodCards(player);
        };

        int totalPages = Math.max(1, (allCards.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        int page = Math.max(0, Math.min(state.getPage(), totalPages - 1));
        state.setPage(page);

        int from = page * PAGE_SIZE;
        int to = Math.min(allCards.size(), from + PAGE_SIZE);
        List<KioskCard> pageCards = allCards.subList(from, to);

        KioskCard focused = null;
        String detailId = state.getSelectedDetailCardId();
        if (detailId != null && !detailId.isBlank()) {
            for (KioskCard c : allCards) {
                if (c.id().equals(detailId)) {
                    focused = c;
                    break;
                }
            }
            if (focused == null) {
                state.setSelectedDetailCardId(null);
            }
        }

        long balRp = getBalance(player, "rupiah");
        long balDm = getBalance(player, "diamond");
        long baitQuota = plugin.getVaultStorage().getStats(player.getUniqueId()).getVirtualBait();
        String subtitle = "Rp " + String.format("%,d", balRp)
                + "  |  " + String.format("%,d", balDm) + " DM"
                + "  |  Umpan: " + String.format("%,d", baitQuota);

        return new KioskView(
                "Kios Dermaga Memancing",
                subtitle,
                tabs,
                activeTab,
                pageCards,
                focused,
                page,
                totalPages,
                KioskBoardSpec.DEFAULT_HINT
        );
    }

    @Override
    public void onCardPrimaryAction(@NotNull Player player, @NotNull KioskSessionState state, @NotNull String cardId) {
        if (cardId.startsWith("rod:")) {
            buyRod(player, state, cardId.substring(4), false);
        } else if (cardId.startsWith("bait:")) {
            buyBaitPackage(player, state, cardId.substring(5), false);
        } else if (cardId.startsWith("chum:")) {
            buyChum(player, state, cardId.substring(5));
        } else if (cardId.startsWith("bobber:")) {
            handleBobberAction(player, state, cardId.substring(7));
        } else if (cardId.startsWith("market:")) {
            handleMarketAction(player, state, cardId.substring(7));
        }
    }

    @Override
    public void onCardSecondaryAction(@NotNull Player player, @NotNull KioskSessionState state, @NotNull String cardId) {
        if (cardId.startsWith("rod:")) {
            buyRod(player, state, cardId.substring(4), true);
        } else if (cardId.startsWith("bait:")) {
            buyBaitPackage(player, state, cardId.substring(5), true);
        }
    }

    @Override
    public void onFallbackChestOpen(@NotNull Player player) {
        new FishingProfileGUI(plugin, player).open();
    }

    private List<KioskCard> buildRodCards(@NotNull Player player) {
        List<KioskCard> cards = new ArrayList<>();
        int playerLv = plugin.getPlayerCoreLevel(player);
        boolean bypassLv = plugin.canBypassRodLevel(player);
        long balRp = getBalance(player, "rupiah");
        long balDm = getBalance(player, "diamond");

        for (FishingRodData rod : plugin.getRodManager().getAllRods()) {
            String title = stripMm(rod.getDisplayName());
            boolean levelOk = bypassLv || rod.getMinLevel() <= 0 || playerLv >= rod.getMinLevel();
            String badge = rod.getMinLevel() > 0 ? ("LV " + rod.getMinLevel()) : "PEMULA";
            int accent = rod.getPriceDiamond() > 0 && rod.getPriceRupiah() <= 0
                    ? 0x38BDF8
                    : (levelOk ? 0xC9A45C : 0xEF4444);

            String priceLine = rod.getPriceRupiah() > 0
                    ? "Rp " + String.format("%,d", Math.round(rod.getPriceRupiah()))
                    : (rod.getPriceDiamond() > 0 ? String.format("%,d DM", Math.round(rod.getPriceDiamond())) : "Eksklusif");
            if (rod.getPriceRupiah() > 0 && rod.getPriceDiamond() > 0) {
                priceLine += " / " + String.format("%,d DM", Math.round(rod.getPriceDiamond()));
            }

            List<String> lines = new ArrayList<>();
            lines.add("Level minimal: " + (rod.getMinLevel() <= 0 ? "Bebas" : "Lv " + rod.getMinLevel() + " (Kamu: " + playerLv + ")"));
            lines.add("Keberuntungan: +" + Math.round(rod.getLuckBonus() * 100.0) + "%  |  Berat: +" + Math.round(rod.getWeightBonus() * 100.0) + "%");
            lines.add("Jeda auto: " + rod.getCatchSpeedSeconds() + "d  |  Kontrol: " + String.format(Locale.US, "%+.2f", rod.getControl()));
            String passive = stripMm(rod.getPassiveDisplayLabel());
            if (!passive.isBlank()) {
                lines.add("Pasif: " + passive);
            }
            for (String d : rod.getDescription()) {
                String clean = stripMm(d);
                if (!clean.isBlank() && lines.size() < 7) {
                    lines.add(clean);
                }
            }

            String primaryLabel = rod.getPriceRupiah() > 0 ? "Beli (Rupiah)" : "Terkunci";
            boolean primaryEnabled = levelOk && rod.getPriceRupiah() > 0 && balRp >= rod.getPriceRupiah();
            String secondaryLabel = rod.getPriceDiamond() > 0 ? "Beli (DM)" : null;
            boolean secondaryEnabled = levelOk && rod.getPriceDiamond() > 0 && balDm >= rod.getPriceDiamond();

            cards.add(new KioskCard(
                    "rod:" + rod.getId(),
                    title,
                    "Mode: " + rod.getAutoMode().name(),
                    priceLine,
                    badge,
                    accent,
                    plugin.getRodManager().createRod(rod),
                    lines,
                    primaryLabel,
                    secondaryLabel,
                    primaryEnabled,
                    secondaryEnabled
            ));
        }
        return cards;
    }

    private List<KioskCard> buildBaitCards(@NotNull Player player) {
        List<KioskCard> cards = new ArrayList<>();
        long balRp = getBalance(player, "rupiah");
        long balDm = getBalance(player, "diamond");

        for (ShopConfigManager.BaitPackageData pkg : plugin.getShopConfigManager().getBaitPackages()) {
            ItemStack preview = new ItemStack(pkg.material() != null ? pkg.material() : Material.GLOW_BERRIES);
            ItemMeta meta = preview.getItemMeta();
            if (meta != null && pkg.customModelData() > 0) {
                meta.setCustomModelData(pkg.customModelData());
                preview.setItemMeta(meta);
            }
            List<String> lines = new ArrayList<>();
            lines.add("Kuota umpan virtual: +" + String.format("%,d", pkg.amount()));
            for (String d : pkg.desc()) {
                String clean = stripMm(d);
                if (!clean.isBlank() && lines.size() < 6) lines.add(clean);
            }
            String priceLine = pkg.priceRupiah() > 0
                    ? "Rp " + String.format("%,d", pkg.priceRupiah())
                    : String.format("%,d DM", pkg.priceDiamond());
            if (pkg.priceRupiah() > 0 && pkg.priceDiamond() > 0) {
                priceLine += " / " + String.format("%,d DM", pkg.priceDiamond());
            }

            cards.add(new KioskCard(
                    "bait:" + pkg.key(),
                    stripMm(pkg.displayName()),
                    "+" + pkg.amount() + " Kuota Umpan",
                    priceLine,
                    "UMPAN",
                    0x22C55E,
                    preview,
                    lines,
                    "Beli (Rupiah)",
                    pkg.priceDiamond() > 0 ? "Beli (DM)" : null,
                    pkg.priceRupiah() > 0 && balRp >= pkg.priceRupiah(),
                    pkg.priceDiamond() > 0 && balDm >= pkg.priceDiamond()
            ));
        }

        addChumCard(cards, FishingSpotService.SpotType.LUCKY_CHUM, PRICE_CHUM_LUCKY, balRp);
        addChumCard(cards, FishingSpotService.SpotType.FRENZY_CHUM, PRICE_CHUM_FRENZY, balRp);
        addChumCard(cards, FishingSpotService.SpotType.ABYSSAL_CHUM, PRICE_CHUM_ABYSSAL, balRp);
        return cards;
    }

    private void addChumCard(List<KioskCard> cards, FishingSpotService.SpotType type, long priceRp, long balRp) {
        ItemStack icon = plugin.getSpotService() != null
                ? plugin.getSpotService().createChumItem(type, 1)
                : new ItemStack(Material.GLOW_BERRIES);
        cards.add(new KioskCard(
                "chum:" + type.getId(),
                stripMm(type.getDisplayName()),
                "Spot Lempar (" + type.getInitialCharges() + "x)",
                "Rp " + String.format("%,d", priceRp),
                "CHUM",
                type.getDustColor().asRGB(),
                icon,
                List.of(
                        "Lempar (Q) ke air atau lava untuk membuka Spot.",
                        "Efek: " + stripMm(type.getShortEffect()),
                        "Kapasitas: " + type.getInitialCharges() + " tangkapan bersama."
                ),
                "Beli 1x (Rp)",
                null,
                balRp >= priceRp,
                false
        ));
    }

    private List<KioskCard> buildBobberCards(@NotNull Player player) {
        List<KioskCard> cards = new ArrayList<>();
        PlayerFishingStats stats = plugin.getVaultStorage().getStats(player.getUniqueId());
        String selected = stats.getSelectedBobber();
        long balRp = getBalance(player, "rupiah");

        boolean autoActive = selected == null || selected.equalsIgnoreCase(BobberCosmetic.MODE_AUTO);
        cards.add(new KioskCard(
                "bobber:" + BobberCosmetic.MODE_AUTO,
                "Mode Otomatis",
                "Menyesuaikan joran aktif",
                autoActive ? "TERPASANG" : "Gratis",
                autoActive ? "AKTIF" : "AUTO",
                0xF5C542,
                new ItemStack(Material.COMPASS),
                List.of(
                        "Pelampung otomatis mengikuti tema joran Anda.",
                        "Status: " + (autoActive ? "Sedang dipakai" : "Belum dipakai")
                ),
                autoActive ? "Aktif" : "Pasang Auto",
                null,
                !autoActive,
                false
        ));

        for (BobberCosmetic b : BobberCosmetic.values()) {
            boolean unlocked = b.isUnlockedFor(player, stats);
            boolean active = b.getId().equalsIgnoreCase(selected);
            ItemStack preview = new ItemStack(Material.CLAY_BALL);
            ItemMeta meta = preview.getItemMeta();
            if (meta != null) {
                meta.setCustomModelData(b.getCustomModelData());
                preview.setItemMeta(meta);
            }
            String priceLine = active ? "TERPASANG" : (unlocked ? "Terbuka" : (b.getPriceRupiah() > 0 ? "Rp " + String.format("%,d", b.getPriceRupiah()) : "Terkunci"));
            cards.add(new KioskCard(
                    "bobber:" + b.getId(),
                    stripMm(b.getDisplayName()),
                    unlocked ? "Siap dipasang" : stripMm(b.formatUnlockRequirement()),
                    priceLine,
                    active ? "AKTIF" : (unlocked ? "MILIK" : "KUNCI"),
                    active ? 0x22C55E : (unlocked ? 0xC084FC : 0x64748B),
                    preview,
                    List.of(
                            stripMm(b.getDescription()),
                            "Syarat: " + stripMm(b.formatUnlockRequirement()),
                            "Status: " + (active ? "Sedang dipakai" : (unlocked ? "Sudah terbuka" : "Terkunci"))
                    ),
                    active ? "Aktif" : (unlocked ? "Pasang" : "Beli & Pasang"),
                    null,
                    !active && (unlocked || (b.getPriceRupiah() > 0 && balRp >= b.getPriceRupiah())),
                    false
            ));
        }
        return cards;
    }

    private List<KioskCard> buildMarketCards(@NotNull Player player) {
        int fishCount = 0;
        double totalKg = 0.0;
        double totalRp = 0.0;
        Inventory pInv = player.getInventory();
        for (int i = 0; i < 36; i++) {
            ItemStack item = pInv.getItem(i);
            if (item != null && item.getType() != Material.AIR && plugin.getLootGenerator().isFish(item)) {
                double p = plugin.getLootGenerator().getEffectiveSellPrice(item);
                if (p <= 0.0) continue;
                fishCount += item.getAmount();
                totalKg += plugin.getLootGenerator().getFishWeight(item) * item.getAmount();
                totalRp += p;
            }
        }
        List<KioskCard> cards = new ArrayList<>();
        cards.add(new KioskCard(
                "market:sell_all",
                "Jual Cepat Semua",
                fishCount + " ikan (" + String.format(Locale.US, "%.1f", totalKg) + " kg)",
                "Rp " + String.format("%,d", Math.round(totalRp)),
                "INSTAN",
                fishCount > 0 ? 0x22C55E : 0x64748B,
                new ItemStack(Material.GOLD_INGOT),
                List.of(
                        "Menjual semua ikan di slot tas 0-35 secara aman.",
                        "Slot offhand (tangan kiri) tetap dilindungi.",
                        "Estimasi hasil: Rp " + String.format("%,d", Math.round(totalRp))
                ),
                fishCount > 0 ? "Jual Sekarang" : "Tas Kosong",
                null,
                fishCount > 0 && totalRp > 0.0,
                false
        ));
        cards.add(navCard("market:open_sell_gui", "Kotak Jual Ikan", "Pilih ikan manual", "BUKA GUI", 0xF5C542, Material.COD,
                "Membuka kotak jual manual (/fish sell)."));
        cards.add(navCard("market:open_vault", "Brankas Ikan", "Simpan tangkapan", "VAULT", 0x38BDF8, Material.ENDER_CHEST,
                "Membuka brankas penyimpanan pribadi (/fish vault)."));
        cards.add(navCard("market:open_delivery", "Kontrak Primadona", "Bonus harga 1.5x", "KONTRAK", 0xF97316, Material.GOLD_BLOCK,
                "Membuka rotasi kontrak pengiriman 6 jam."));
        cards.add(navCard("market:open_rod_shop", "Toko Joran Klasik", "Tampilan chest GUI", "KLASIK", 0x94A3B8, Material.FISHING_ROD,
                "Membuka menu toko joran klasik (/fish shop)."));
        cards.add(navCard("market:open_hub", "Hub Memancing", "Semua 21 modul", "HUB", 0xC084FC, Material.KNOWLEDGE_BOOK,
                "Kembali ke Hub Memancing utama (/fish)."));
        return cards;
    }

    private KioskCard navCard(String id, String title, String subtitle, String badge, int accent, Material mat, String desc) {
        return new KioskCard(
                id, title, subtitle, "Klik untuk membuka", badge, accent,
                new ItemStack(mat),
                List.of(desc, "Kios akan ditutup otomatis saat menu dibuka."),
                "Buka Menu", null, true, false
        );
    }

    private void buyRod(@NotNull Player player, @NotNull KioskSessionState state, @NotNull String rodId, boolean withDiamond) {
        FishingRodData rod = plugin.getRodManager().getRodData(rodId);
        if (rod == null) {
            fail(player, state, "Joran tidak ditemukan.");
            return;
        }
        int playerLv = plugin.getPlayerCoreLevel(player);
        if (rod.getMinLevel() > 0 && !plugin.canBypassRodLevel(player) && playerLv < rod.getMinLevel()) {
            fail(player, state, "Level kurang (butuh Lv " + rod.getMinLevel() + ").");
            return;
        }
        if (!ApexsionsEconomyProvider.isAvailable()) {
            fail(player, state, "Ekonomi sedang tidak tersedia.");
            return;
        }
        double cost = withDiamond ? rod.getPriceDiamond() : rod.getPriceRupiah();
        String currencyId = withDiamond ? "diamond" : "rupiah";
        String label = withDiamond ? String.format("%,d DM", Math.round(cost)) : "Rp " + String.format("%,d", Math.round(cost));
        if (cost <= 0.0) {
            fail(player, state, "Tidak dijual dengan mata uang ini.");
            return;
        }
        ApexsionsEconomyAPI eco = ApexsionsEconomyProvider.get();
        if (!eco.has(player.getUniqueId(), currencyId, cost)) {
            fail(player, state, "Saldo tidak cukup (" + label + ").");
            return;
        }
        if (player.getInventory().firstEmpty() == -1) {
            fail(player, state, "Tas penuh! Kosongkan 1 slot dulu.");
            return;
        }
        if (!eco.withdraw(player.getUniqueId(), currencyId, cost)) {
            fail(player, state, "Penarikan gagal, pembelian dibatalkan.");
            return;
        }
        player.getInventory().addItem(plugin.getRodManager().createRod(rod));
        succeed(player, state, "Berhasil membeli " + stripMm(rod.getDisplayName()) + "!");
        player.sendMessage(plugin.prefixedMessage("<green>Berhasil membeli </green>")
                .append(mm.deserialize(rod.getDisplayName()))
                .append(mm.deserialize("<green> seharga <yellow>" + label + "</yellow>.</green>")));
    }

    private void buyBaitPackage(@NotNull Player player, @NotNull KioskSessionState state, @NotNull String pkgKey, boolean withDiamond) {
        ShopConfigManager.BaitPackageData target = null;
        for (ShopConfigManager.BaitPackageData pkg : plugin.getShopConfigManager().getBaitPackages()) {
            if (pkg.key().equals(pkgKey)) {
                target = pkg;
                break;
            }
        }
        if (target == null || !ApexsionsEconomyProvider.isAvailable()) {
            fail(player, state, "Paket umpan tidak tersedia.");
            return;
        }
        long cost = withDiamond ? target.priceDiamond() : target.priceRupiah();
        String currencyId = withDiamond ? "diamond" : "rupiah";
        String label = withDiamond ? String.format("%,d DM", cost) : "Rp " + String.format("%,d", cost);
        if (cost <= 0) {
            fail(player, state, "Tidak dijual dengan mata uang ini.");
            return;
        }
        ApexsionsEconomyAPI eco = ApexsionsEconomyProvider.get();
        if (!eco.has(player.getUniqueId(), currencyId, cost) || !eco.withdraw(player.getUniqueId(), currencyId, cost)) {
            fail(player, state, "Saldo tidak cukup (" + label + ").");
            return;
        }
        PlayerFishingStats stats = plugin.getVaultStorage().getStats(player.getUniqueId());
        stats.addVirtualBait(target.amount());
        plugin.getVaultStorage().savePlayerData(player.getUniqueId());
        succeed(player, state, "+" + target.amount() + " kuota umpan ditambahkan!");
    }

    private void buyChum(@NotNull Player player, @NotNull KioskSessionState state, @NotNull String chumId) {
        FishingSpotService.SpotType type = FishingSpotService.SpotType.fromId(chumId);
        if (type == null || plugin.getSpotService() == null || !ApexsionsEconomyProvider.isAvailable()) {
            fail(player, state, "Chum tidak tersedia.");
            return;
        }
        long price = switch (type) {
            case LUCKY_CHUM -> PRICE_CHUM_LUCKY;
            case FRENZY_CHUM -> PRICE_CHUM_FRENZY;
            case ABYSSAL_CHUM -> PRICE_CHUM_ABYSSAL;
        };
        ApexsionsEconomyAPI eco = ApexsionsEconomyProvider.get();
        if (!eco.has(player.getUniqueId(), "rupiah", price) || !eco.withdraw(player.getUniqueId(), "rupiah", price)) {
            fail(player, state, "Saldo Rupiah kurang (Rp " + String.format("%,d", price) + ").");
            return;
        }
        FishLeapAnimator.deliverSafely(player, plugin.getSpotService().createChumItem(type, 1), plugin);
        succeed(player, state, "Berhasil membeli 1x " + stripMm(type.getDisplayName()) + "!");
    }

    private void handleBobberAction(@NotNull Player player, @NotNull KioskSessionState state, @NotNull String bobberId) {
        PlayerFishingStats stats = plugin.getVaultStorage().getStats(player.getUniqueId());
        if (BobberCosmetic.MODE_AUTO.equalsIgnoreCase(bobberId)) {
            stats.setSelectedBobber(BobberCosmetic.MODE_AUTO);
            plugin.getVaultStorage().savePlayerData(player.getUniqueId());
            if (plugin.getBobberService() != null) plugin.getBobberService().refreshActiveBobber(player);
            succeed(player, state, "Pelampung diatur ke Mode Otomatis.");
            return;
        }
        BobberCosmetic chosen = BobberCosmetic.fromId(bobberId);
        if (chosen == null) {
            fail(player, state, "Pelampung tidak ditemukan.");
            return;
        }
        if (chosen.isUnlockedFor(player, stats)) {
            stats.setSelectedBobber(chosen.getId());
            plugin.getVaultStorage().savePlayerData(player.getUniqueId());
            if (plugin.getBobberService() != null) plugin.getBobberService().refreshActiveBobber(player);
            succeed(player, state, "Pelampung " + stripMm(chosen.getDisplayName()) + " dipasang!");
            return;
        }
        long price = chosen.getPriceRupiah();
        if (price <= 0 || !ApexsionsEconomyProvider.isAvailable()) {
            fail(player, state, "Pelampung masih terkunci.");
            return;
        }
        ApexsionsEconomyAPI eco = ApexsionsEconomyProvider.get();
        if (!eco.has(player.getUniqueId(), "rupiah", price) || !eco.withdraw(player.getUniqueId(), "rupiah", price)) {
            fail(player, state, "Saldo Rupiah kurang (Rp " + String.format("%,d", price) + ").");
            return;
        }
        stats.unlockBobber(chosen.getId());
        stats.setSelectedBobber(chosen.getId());
        plugin.getVaultStorage().savePlayerData(player.getUniqueId());
        if (plugin.getBobberService() != null) plugin.getBobberService().refreshActiveBobber(player);
        succeed(player, state, stripMm(chosen.getDisplayName()) + " dibuka & dipasang!");
    }

    private void handleMarketAction(@NotNull Player player, @NotNull KioskSessionState state, @NotNull String action) {
        if ("sell_all".equals(action)) {
            sellAllInventoryFish(player, state);
            return;
        }
        try {
            if (ApexsionsCoreProvider.isAvailable()) {
                ApexsionsCoreProvider.get().closeWorldKiosk(player.getUniqueId());
            }
        } catch (Throwable ignored) {}
        switch (action) {
            case "open_sell_gui" -> new FishSellGUI(plugin, player).open();
            case "open_vault" -> new FishingVaultGUI(plugin, player).open();
            case "open_delivery" -> new FishingDeliveryGUI(plugin, player).open();
            case "open_rod_shop" -> new RodShopGUI(plugin, player).open();
            default -> new FishingProfileGUI(plugin, player).open();
        }
    }

    private void sellAllInventoryFish(@NotNull Player player, @NotNull KioskSessionState state) {
        if (!ApexsionsEconomyProvider.isAvailable()) {
            fail(player, state, "Ekonomi sedang tidak tersedia.");
            return;
        }
        List<Integer> slots = new ArrayList<>();
        int count = 0;
        double kg = 0.0;
        double totalRp = 0.0;
        Inventory pInv = player.getInventory();
        for (int i = 0; i < 36; i++) {
            ItemStack item = pInv.getItem(i);
            if (item != null && item.getType() != Material.AIR && plugin.getLootGenerator().isFish(item)) {
                double p = plugin.getLootGenerator().getEffectiveSellPrice(item);
                if (p <= 0.0) continue;
                slots.add(i);
                count += item.getAmount();
                kg += plugin.getLootGenerator().getFishWeight(item) * item.getAmount();
                totalRp += p;
            }
        }
        if (count == 0 || totalRp <= 0.0) {
            fail(player, state, "Tidak ada ikan di tas.");
            return;
        }
        try {
            ApexsionsEconomyAPI eco = ApexsionsEconomyProvider.get();
            if (eco.getCurrency("rupiah") == null) {
                fail(player, state, "Mata uang Rupiah tidak aktif.");
                return;
            }
            eco.deposit(player.getUniqueId(), "rupiah", totalRp);
        } catch (Throwable t) {
            plugin.getLogger().severe("Gagal menyetor penjualan kios untuk " + player.getName() + ": " + t.getMessage());
            fail(player, state, "Gagal bayar, ikan tetap aman.");
            return;
        }
        for (int slot : slots) {
            pInv.setItem(slot, null);
        }
        String formatted = String.format("%,d", Math.round(totalRp));
        succeed(player, state, "Terjual " + count + " ikan (Rp " + formatted + ")!");
        player.sendMessage(plugin.configMessage(
                "sell-success",
                "<green>Berhasil menjual <gold>%d ekor ikan</gold> (<yellow>%.2f kg</yellow>) seharga <gold><bold>Rp %s</bold></gold>.</green>",
                count, kg, formatted
        ));
    }

    private long getBalance(@NotNull Player player, @NotNull String currencyId) {
        try {
            if (!ApexsionsEconomyProvider.isAvailable()) return 0L;
            return Math.max(0L, Math.round(ApexsionsEconomyProvider.get().getBalance(player.getUniqueId(), currencyId)));
        } catch (Throwable ignored) {
            return 0L;
        }
    }

    private void succeed(@NotNull Player player, @NotNull KioskSessionState state, @NotNull String msg) {
        state.setStatusMessage(msg, 2200L);
        player.playSound(player.getLocation(), "minecraft:entity.player.levelup", 0.7f, 1.25f);
    }

    private void fail(@NotNull Player player, @NotNull KioskSessionState state, @NotNull String msg) {
        state.setStatusMessage(msg, 2200L);
        player.playSound(player.getLocation(), "minecraft:entity.villager.no", 0.75f, 1.0f);
    }

    static @NotNull String stripMm(@Nullable String raw) {
        if (raw == null || raw.isBlank()) return "";
        return MM_TAG.matcher(raw).replaceAll("").replaceAll("\\s+", " ").trim();
    }
}
