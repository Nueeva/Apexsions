package com.apexsions.economy.service;

import com.apexsions.core.api.Permissions;
import com.apexsions.core.util.ItemSerializer;
import com.apexsions.economy.ApexsionsEconomy;
import com.apexsions.economy.auction.AuctionListing;
import com.apexsions.economy.auction.AuctionStatus;
import com.apexsions.economy.currency.Currency;
import com.apexsions.economy.util.NumberFormatUtil;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Thread-safe, Atomic Auction House Service with Lock Isolation.
 */
public class AuctionService {

    private final ApexsionsEconomy plugin;
    private final Map<String, AuctionListing> activeAuctions = new ConcurrentHashMap<>();
    private final Map<UUID, List<AuctionListing>> playerAuctionsCache = new ConcurrentHashMap<>();

    public AuctionService(ApexsionsEconomy plugin) {
        this.plugin = plugin;
        loadActiveAuctions();
        startExpirationTask();
    }

    public void loadActiveAuctions() {
        plugin.getRepository().loadActiveAuctions().thenAccept(list -> {
            activeAuctions.clear();
            for (AuctionListing al : list) {
                if (al.isExpired()) {
                    al.setStatus(AuctionStatus.EXPIRED);
                    plugin.getRepository().saveAuction(al);
                } else {
                    activeAuctions.put(al.getId(), al);
                }
                playerAuctionsCache.computeIfAbsent(al.getSellerUuid(), k -> Collections.synchronizedList(new ArrayList<>())).add(al);
            }
        });
    }

    private void startExpirationTask() {
        Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            for (AuctionListing al : activeAuctions.values()) {
                if (al.getStatus() == AuctionStatus.ACTIVE && al.isExpired()) {
                    plugin.getCurrencyService().getLockManager().executeWithResourceLock(al.getId(), () -> {
                        if (al.getStatus() == AuctionStatus.ACTIVE && al.isExpired()) {
                            al.setStatus(AuctionStatus.EXPIRED);
                            activeAuctions.remove(al.getId());
                            plugin.getRepository().saveAuction(al);
                        }
                    });
                }
            }
        }, 600L, 600L); // every 30s
    }

    public int getPlayerActiveListingCount(UUID sellerUuid) {
        int count = 0;
        for (AuctionListing al : activeAuctions.values()) {
            if (al.getStatus() == AuctionStatus.ACTIVE && !al.isExpired() && sellerUuid.equals(al.getSellerUuid())) {
                count++;
            }
        }
        return count;
    }

    public int getPlayerListingLimit(Player player) {
        if (player == null) return 3;
        if (player.isOp() || player.hasPermission(Permissions.ADMIN)) return Integer.MAX_VALUE;
        int limit = 3;
        if (player.hasPermission("apexsions.auction.limit.sions") || player.hasPermission(Permissions.RANK_SIONS)) limit = 20;
        else if (player.hasPermission("apexsions.auction.limit.emperor") || player.hasPermission(Permissions.RANK_EMPEROR)) limit = 14;
        else if (player.hasPermission("apexsions.auction.limit.sovereign") || player.hasPermission(Permissions.RANK_SOVEREIGN)) limit = 10;
        else if (player.hasPermission("apexsions.auction.limit.archon") || player.hasPermission(Permissions.RANK_ARCHON)) limit = 7;
        else if (player.hasPermission("apexsions.auction.limit.ascendant") || player.hasPermission(Permissions.RANK_ASCENDANT)) limit = 4;

        // Zenithar Auction Monopoly: +3 extra listing slots
        if (plugin.getCoreHook() != null) {
            String kingdom = plugin.getCoreHook().getPlayerKingdom(player.getUniqueId());
            if ("ZENITHAR".equalsIgnoreCase(kingdom)) {
                limit += 3;
            }
        }
        return limit;
    }

    public boolean createAuction(Player seller, ItemStack item, Currency currency, double price, int durationHours) {
        return createAuction(seller, item, currency, price, durationHours, true);
    }

    public boolean createAuction(Player seller, ItemStack item, Currency currency, double price, int durationHours, boolean takeFromInventory) {
        if (seller == null || item == null || item.getType().isAir() || currency == null || !Double.isFinite(price) || price <= 0) return false;

        int limit = getPlayerListingLimit(seller);

        return plugin.getCurrencyService().getLockManager().executeWithAccountLock(seller.getUniqueId(), () -> {
            int current = getPlayerActiveListingCount(seller.getUniqueId());
            if (current >= limit) {
                seller.sendMessage("§c[✖] Anda telah mencapai batas maksimal listing lelang aktif (" + limit + " barang)!");
                return false;
            }

            if (takeFromInventory) {
                if (!seller.getInventory().containsAtLeast(item, item.getAmount())) {
                    seller.sendMessage("§c[✖] Item di inventori tidak mencukupi untuk dilelang!");
                    return false;
                }
                Map<Integer, ItemStack> leftover = seller.getInventory().removeItem(item.clone());
                if (!leftover.isEmpty()) {
                    seller.sendMessage("§c[✖] Gagal mengambil item dari inventori!");
                    return false;
                }
            }

            String id = UUID.randomUUID().toString().substring(0, 8);
            String itemData = ItemSerializer.toBase64(item);
            long now = System.currentTimeMillis();
            long expiresAt = now + ((long) durationHours * 60 * 60 * 1000);

            AuctionListing listing = new AuctionListing(id, seller.getUniqueId(), seller.getName(), currency.getId(), price, itemData, now, expiresAt, AuctionStatus.ACTIVE, null);
            activeAuctions.put(id, listing);
            playerAuctionsCache.computeIfAbsent(seller.getUniqueId(), k -> Collections.synchronizedList(new ArrayList<>())).add(0, listing);
            plugin.getRepository().saveAuction(listing);

            String itemName = ItemSerializer.getItemDisplayName(item);
            seller.sendMessage("§a[✔] Berhasil mendaftarkan §e" + itemName + " §ake Auction House seharga §e" + NumberFormatUtil.format(price, currency) + "§a!");
            return true;
        });
    }

    public boolean buyAuction(Player buyer, String auctionId) {
        if (buyer == null || auctionId == null) return false;

        TransactionLockManager lockManager = plugin.getCurrencyService().getLockManager();
        return lockManager.executeWithResourceLock(auctionId, () -> {
            AuctionListing listing = activeAuctions.get(auctionId);
            if (listing == null || listing.getStatus() != AuctionStatus.ACTIVE || listing.isExpired()) {
                buyer.sendMessage("§cBarang lelang ini sudah tidak tersedia atau telah kedaluwarsa!");
                return false;
            }

            if (buyer.getUniqueId().equals(listing.getSellerUuid())) {
                buyer.sendMessage("§cAnda tidak dapat membeli barang lelang milik Anda sendiri!");
                return false;
            }

            Currency currency = plugin.getCurrencyRegistry().get(listing.getCurrencyId());
            if (currency == null) {
                buyer.sendMessage("§cMata uang untuk transaksi ini tidak dikenali.");
                return false;
            }

            return lockManager.executeWithDualAccountLock(buyer.getUniqueId(), listing.getSellerUuid(), () -> {
                CurrencyService cs = plugin.getCurrencyService();
                if (!cs.has(buyer.getUniqueId(), currency.getId(), listing.getPrice())) {
                    buyer.sendMessage("§cSaldo " + currency.getDisplayName() + " Anda tidak mencukupi untuk membeli barang ini!");
                    return false;
                }

                double taxPercent = plugin.getConfig().getDouble("auction.tax-percent", 5.0);
                String kingdom = plugin.getCoreHook() != null ? plugin.getCoreHook().getPlayerKingdom(listing.getSellerUuid()) : "ZENITHAR";
                if (kingdom == null || kingdom.equalsIgnoreCase("NONE")) {
                    kingdom = "ZENITHAR";
                }
                // Zenithar Aristocratic Privilege: 30% discount on auction tax!
                if ("ZENITHAR".equalsIgnoreCase(kingdom)) {
                    taxPercent = taxPercent * 0.70;
                }
                double taxAmount = Math.max(0, Math.floor(listing.getPrice() * (taxPercent / 100.0)));
                double sellerNet = listing.getPrice() - taxAmount;

                // 1. Withdraw money from buyer & Deposit net to seller atomically
                if (!cs.removeBalance(buyer.getUniqueId(), currency.getId(), listing.getPrice())) {
                    buyer.sendMessage("§cGagal memproses pembayaran lelang.");
                    return false;
                }
                cs.addBalance(listing.getSellerUuid(), currency.getId(), sellerNet);

                // Deposit tax into kingdom treasury
                if (taxAmount > 0) {
                    plugin.getRepository().depositKingdomTreasury(kingdom, currency.getId(), taxAmount);
                }

                // 2. Mark auction as sold
                listing.setStatus(AuctionStatus.SOLD);
                listing.setBuyerUuid(buyer.getUniqueId());
                activeAuctions.remove(auctionId);
                plugin.getRepository().saveAuction(listing);

                // 3. Give item to buyer safely on Main Thread
                ItemStack item = listing.getItemStack();
                if (item != null) {
                    HashMap<Integer, ItemStack> overflow = buyer.getInventory().addItem(item);
                    if (!overflow.isEmpty()) {
                        for (ItemStack drop : overflow.values()) {
                            buyer.getWorld().dropItemNaturally(buyer.getLocation(), drop);
                        }
                    }
                }

                String itemName = item != null ? ItemSerializer.getItemDisplayName(item) : "Item";
                buyer.sendMessage("§a[✔] Selamat! Anda berhasil membeli §e" + itemName + " §aseharga §e" + NumberFormatUtil.format(listing.getPrice(), currency) + "§a!");

                // Notify seller if online
                Player seller = Bukkit.getPlayer(listing.getSellerUuid());
                if (seller != null && seller.isOnline()) {
                    String taxInfo = taxAmount > 0 ? " §7(Pajak Kas Kerajaan " + (int) taxPercent + "%: §c-" + NumberFormatUtil.format(taxAmount, currency) + "§7)" : "";
                    seller.sendMessage("§a[✔] Barang lelang Anda (§e" + itemName + "§a) telah dibeli oleh §e" + buyer.getName() + "§a! Anda menerima §e" + NumberFormatUtil.format(sellerNet, currency) + taxInfo);
                    try {
                        if (com.apexsions.core.api.ApexsionsCoreProvider.isAvailable()) {
                            var coreApi = com.apexsions.core.api.ApexsionsCoreProvider.get();
                            coreApi.playCustomSound(seller, "sfx.coin_chime", 0.65f, 1.0f);
                            coreApi.sendToast(seller, "GOAL", item, "<#4ade80><bold>Lelang Terjual!</bold></#4ade80>", "<yellow>+" + NumberFormatUtil.format(sellerNet, currency) + "</yellow>");
                        }
                    } catch (Throwable ignored) {}
                }

                return true;
            });
        });
    }

    public boolean cancelAuction(Player seller, String auctionId) {
        if (seller == null || auctionId == null) return false;

        TransactionLockManager lockManager = plugin.getCurrencyService().getLockManager();
        return lockManager.executeWithResourceLock(auctionId, () -> {
            AuctionListing listing = activeAuctions.get(auctionId);
            if (listing == null || listing.getStatus() != AuctionStatus.ACTIVE) {
                seller.sendMessage("§cLelang tidak ditemukan atau sudah tidak aktif!");
                return false;
            }

            if (!seller.getUniqueId().equals(listing.getSellerUuid())) {
                seller.sendMessage("§cAnda bukan pemilik barang lelang ini!");
                return false;
            }

            return lockManager.executeWithAccountLock(seller.getUniqueId(), () -> {
                listing.setStatus(AuctionStatus.CANCELLED);
                activeAuctions.remove(auctionId);
                plugin.getRepository().saveAuction(listing);

                // Return item
                ItemStack item = listing.getItemStack();
                if (item != null) {
                    HashMap<Integer, ItemStack> overflow = seller.getInventory().addItem(item);
                    if (!overflow.isEmpty()) {
                        for (ItemStack drop : overflow.values()) {
                            seller.getWorld().dropItemNaturally(seller.getLocation(), drop);
                        }
                    }
                }

                seller.sendMessage("§a[✔] Lelang berhasil dibatalkan dan barang telah dikembalikan ke inventory Anda.");
                return true;
            });
        });
    }

    public boolean updateAuctionPrice(Player seller, String auctionId, double newPrice) {
        if (seller == null || auctionId == null || newPrice <= 0 || Double.isNaN(newPrice) || Double.isInfinite(newPrice)) return false;

        TransactionLockManager lockManager = plugin.getCurrencyService().getLockManager();
        return lockManager.executeWithResourceLock(auctionId, () -> {
            AuctionListing listing = activeAuctions.get(auctionId);
            if (listing == null || listing.getStatus() != AuctionStatus.ACTIVE) {
                seller.sendMessage("§cLelang tidak ditemukan atau sudah tidak aktif!");
                return false;
            }

            if (!seller.getUniqueId().equals(listing.getSellerUuid())) {
                seller.sendMessage("§cAnda bukan pemilik barang lelang ini!");
                return false;
            }

            listing.setPrice(newPrice);
            plugin.getRepository().saveAuction(listing);

            Currency curr = plugin.getCurrencyRegistry().get(listing.getCurrencyId());
            seller.sendMessage("§a[✔] Berhasil mengubah harga lelang menjadi §e" + NumberFormatUtil.format(newPrice, curr) + "§a!");
            return true;
        });
    }

    public boolean claimExpiredAuction(Player seller, AuctionListing listing) {
        if (seller == null || listing == null) return false;
        if (!seller.getUniqueId().equals(listing.getSellerUuid())) return false;

        TransactionLockManager lockManager = plugin.getCurrencyService().getLockManager();
        return lockManager.executeWithResourceLock(listing.getId(), () -> {
            if (listing.getStatus() != AuctionStatus.EXPIRED) return false;

            return lockManager.executeWithAccountLock(seller.getUniqueId(), () -> {
                listing.setStatus(AuctionStatus.CANCELLED);
                plugin.getRepository().saveAuction(listing);

                ItemStack item = listing.getItemStack();
                if (item != null) {
                    HashMap<Integer, ItemStack> overflow = seller.getInventory().addItem(item);
                    if (!overflow.isEmpty()) {
                        for (ItemStack drop : overflow.values()) {
                            seller.getWorld().dropItemNaturally(seller.getLocation(), drop);
                        }
                    }
                }

                seller.sendMessage("§a[✔] Barang lelang kedaluwarsa berhasil diklaim kembali!");
                return true;
            });
        });
    }

    public Collection<AuctionListing> getActiveAuctions() {
        return Collections.unmodifiableCollection(activeAuctions.values());
    }

    public List<AuctionListing> getPlayerAuctionsCached(UUID sellerUuid) {
        List<AuctionListing> list = playerAuctionsCache.get(sellerUuid);
        if (list != null) {
            return new ArrayList<>(list);
        }
        return List.of();
    }

    public CompletableFuture<List<AuctionListing>> getPlayerAuctions(UUID sellerUuid) {
        return plugin.getRepository().loadPlayerAuctions(sellerUuid);
    }

    public int cleanupExpiredAuctions() {
        int count = 0;
        for (AuctionListing al : new ArrayList<>(activeAuctions.values())) {
            if (al.isExpired() || al.getStatus() == AuctionStatus.EXPIRED) {
                al.setStatus(AuctionStatus.EXPIRED);
                activeAuctions.remove(al.getId());
                plugin.getRepository().saveAuction(al);
                count++;
            }
        }
        return count;
    }
}
