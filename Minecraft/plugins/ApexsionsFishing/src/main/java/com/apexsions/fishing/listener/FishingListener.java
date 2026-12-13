package com.apexsions.fishing.listener;

import com.apexsions.core.api.ApexsionsCoreProvider;
import com.apexsions.core.level.xp.XpSource;
import com.apexsions.fishing.ApexsionsFishing;
import com.apexsions.fishing.model.CatchType;
import com.apexsions.fishing.model.FishingZone;
import com.apexsions.fishing.service.LootGenerator;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

public class FishingListener implements Listener {

    private final ApexsionsFishing plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public FishingListener(ApexsionsFishing plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        plugin.getVaultStorage().preloadPlayerAsync(player.getUniqueId());
        plugin.getZoneManager().updatePlayerZone(player);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlayerFish(PlayerFishEvent event) {
        Player player = event.getPlayer();
        ItemStack rod = event.getHand() != null ? player.getInventory().getItem(event.getHand()) : null;
        if (rod == null || rod.getType() != Material.FISHING_ROD) {
            rod = player.getInventory().getItemInMainHand();
            if (rod.getType() != Material.FISHING_ROD) {
                rod = player.getInventory().getItemInOffHand();
            }
        }

        switch (event.getState()) {
            case FISHING -> {
                if (plugin.getRodManager().isCustomRod(rod)) {
                    plugin.getRodManager().refreshRodLore(rod);
                }
                boolean isAutoRod = plugin.getRodManager().isAutoCatchRod(rod);
                boolean autoEnabled = plugin.getAfkFishingService().isAutoFishingEnabled(player);
                if (event.getHook() != null && isAutoRod && autoEnabled) {
                    int bait = plugin.getVaultStorage().getStats(player.getUniqueId()).getVirtualBait();
                    if (bait <= 0) {
                        event.setCancelled(true);
                        event.getHook().remove();
                        player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 0.8f);
                        player.sendMessage(plugin.prefixedMessage("<red>Kuota umpan kosong.</red> <gray>Pancingan Auto-Catch membutuhkan kuota umpan virtual. Beli di <yellow>/fish bait</yellow>, atau matikan auto-catch lewat <yellow>/autofish</yellow>.</gray>"));
                        return;
                    }
                    plugin.getAfkFishingService().registerCast(player, event.getHook(), rod);
                } else if (event.getHook() != null) {
                    FishingZone zone = plugin.getZoneManager().getZoneAt(event.getHook().getLocation());
                    if (zone == null) {
                        zone = plugin.getZoneManager().getZoneAt(player.getLocation());
                    }
                    if (zone != null && plugin.getConfig().getBoolean("settings.zones.show-zone-actionbar", true)) {
                        player.sendActionBar(mm.deserialize("<#38bdf8>Zona</#38bdf8> ")
                                .append(mm.deserialize(zone.getDisplayName()))
                                .append(mm.deserialize(" <dark_gray>|</dark_gray> <yellow>Rate x" + zone.getRateMultiplier()
                                        + "</yellow> <dark_gray>|</dark_gray> <gold>Rarity x" + zone.getRarityMultiplier() + "</gold>")));
                    } else if (isAutoRod && !autoEnabled) {
                        player.sendActionBar(mm.deserialize("<gray>Auto-Catch: <red>NONAKTIF</red> <dark_gray>|</dark_gray> Mode Manual (<yellow>/autofish</yellow>)</gray>"));
                    }
                }
            }

            case BITE -> {
                if (plugin.getRodManager().isAutoCatchRod(rod)
                        && plugin.getAfkFishingService().isAutoFishingEnabled(player)
                        && event.getHook() != null) {
                    plugin.getAfkFishingService().triggerBiteCatch(player, event.getHook(), rod);
                }
            }

            case REEL_IN, IN_GROUND, FAILED_ATTEMPT -> plugin.getAfkFishingService().cancelCast(player);

            case CAUGHT_FISH -> {
                plugin.getAfkFishingService().cancelCast(player);
                if (event.getCaught() instanceof Item caughtEntity) {
                    FishingZone zone = plugin.getZoneManager().getZoneAt(caughtEntity.getLocation());
                    if (zone == null) {
                        zone = plugin.getZoneManager().getZoneAt(player.getLocation());
                    }
                    LootGenerator.CatchResult res = plugin.getLootGenerator().generateCatch(player, rod, zone);
                    if (res == null) {
                        event.setCancelled(true);
                        caughtEntity.remove();
                        player.sendMessage(plugin.prefixedMessage("<red>Tangkapan gagal: tabel loot memancing kosong. Hubungi admin server.</red>"));
                        return;
                    }
                    caughtEntity.setItemStack(res.item);

                    if (zone != null && zone.getXpMultiplier() > 1.0) {
                        int bonusExp = (int) Math.round(5 * (zone.getXpMultiplier() - 1.0));
                        if (bonusExp > 0) {
                            player.giveExp(bonusExp);
                        }
                    }

                    // Award rarity/zone bonus Core XP (ApexsionsCore FishingXpHandler already awards base 10 XP on CAUGHT_FISH)
                    awardManualBonusCoreXp(player, res, zone);

                    if (res.isFish) {
                        plugin.getVaultStorage().getStats(player.getUniqueId()).recordCatch(
                                res.lootItem.getId(),
                                res.lootItem.getDisplayName(),
                                res.weightKg,
                                res.isSecret
                        );
                        plugin.getVaultStorage().savePlayerData(player.getUniqueId());
                        player.sendActionBar(mm.deserialize("<green>Tangkapan:</green> ")
                                .append(mm.deserialize(res.lootItem.getDisplayName()))
                                .append(mm.deserialize(" <gold>(" + String.format(Locale.US, "%.2f", res.weightKg) + " kg)</gold>")));
                    } else if (res.lootItem.getCatchType() == CatchType.JUNK) {
                        player.sendActionBar(mm.deserialize("<gray>Sampah Perairan:</gray> ")
                                .append(mm.deserialize(res.lootItem.getDisplayName())));
                    } else if (res.lootItem.getCatchType() == CatchType.TREASURE) {
                        player.sendActionBar(mm.deserialize("<aqua>Harta Karun:</aqua> ")
                                .append(mm.deserialize(res.lootItem.getDisplayName())));
                    }

                    plugin.getAfkFishingService().notifyRareCatch(player, res);
                }
            }

            default -> {}
        }
    }

    private void awardManualBonusCoreXp(Player player, LootGenerator.CatchResult res, @Nullable FishingZone zone) {
        try {
            if (!ApexsionsCoreProvider.isAvailable()) return;
            long rarityBonus = 0L;
            if (res.isFish) {
                rarityBonus = switch (res.lootItem.getRarity()) {
                    case COMMON -> 0L;
                    case UNCOMMON -> 6L;
                    case RARE -> 20L;
                    case EPIC -> 40L;
                    case LEGENDARY -> 90L;
                    case SECRET -> 240L;
                };
            }
            long totalTarget = 10L + rarityBonus;
            long zoneExtra = (zone != null && zone.getXpMultiplier() > 1.0)
                    ? Math.round(totalTarget * (zone.getXpMultiplier() - 1.0))
                    : 0L;
            long extraXp = rarityBonus + zoneExtra;
            if (extraXp > 0L) {
                ApexsionsCoreProvider.get().addXp(player.getUniqueId(), extraXp, XpSource.FISHING);
            }
        } catch (Throwable ignored) {}
    }

    // Protect custom trophy fish from accidental eating or crafting (e.g. Conduit from Secret fish)

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlayerConsume(PlayerItemConsumeEvent event) {
        if (plugin.getLootGenerator().isFish(event.getItem())) {
            event.setCancelled(true);
            Player player = event.getPlayer();
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            player.sendMessage(plugin.prefixedMessage("<red>Ikan tangkapan khusus tidak dapat dimakan. Jual di <yellow>/fish sell</yellow> atau simpan di <yellow>/vault</yellow>.</red>"));
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPrepareCraft(PrepareItemCraftEvent event) {
        ItemStack[] matrix = event.getInventory().getMatrix();
        for (ItemStack item : matrix) {
            if (item != null && !item.getType().isAir() && plugin.getLootGenerator().isFish(item)) {
                event.getInventory().setResult(null);
                return;
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCraftItem(CraftItemEvent event) {
        for (ItemStack item : event.getInventory().getMatrix()) {
            if (item != null && !item.getType().isAir() && plugin.getLootGenerator().isFish(item)) {
                event.setCancelled(true);
                if (event.getWhoClicked() instanceof Player player) {
                    player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
                    player.sendMessage(plugin.prefixedMessage("<red>Ikan tangkapan khusus tidak dapat digunakan untuk crafting.</red>"));
                }
                return;
            }
        }
    }

    // AFK fishing cancellation guards

    @EventHandler
    public void onItemHeldChange(PlayerItemHeldEvent event) {
        plugin.getAfkFishingService().cancelCast(event.getPlayer());
    }

    @EventHandler
    public void onSwapHand(PlayerSwapHandItemsEvent event) {
        plugin.getAfkFishingService().cancelCast(event.getPlayer());
    }

    @EventHandler
    public void onDropItem(PlayerDropItemEvent event) {
        if (event.getItemDrop().getItemStack().getType() == Material.FISHING_ROD) {
            plugin.getAfkFishingService().cancelCast(event.getPlayer());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!plugin.getAfkFishingService().hasActiveSession(player.getUniqueId())) return;

        int heldSlot = player.getInventory().getHeldItemSlot();
        boolean touchesRod = (event.getCurrentItem() != null && event.getCurrentItem().getType() == Material.FISHING_ROD)
                || (event.getCursor() != null && event.getCursor().getType() == Material.FISHING_ROD)
                || event.getClick() == ClickType.SWAP_OFFHAND
                || (event.getClick() == ClickType.NUMBER_KEY && event.getHotbarButton() == heldSlot)
                || (event.getClickedInventory() != null
                    && event.getClickedInventory().equals(player.getInventory())
                    && (event.getSlot() == heldSlot || event.getSlot() == 40));

        if (touchesRod) {
            plugin.getAfkFishingService().cancelCast(player);
        }
    }

    @EventHandler
    public void onTeleport(PlayerTeleportEvent event) {
        plugin.getAfkFishingService().cancelCast(event.getPlayer());
        plugin.getZoneManager().updatePlayerZone(event.getPlayer());
    }

    @EventHandler
    public void onChangedWorld(PlayerChangedWorldEvent event) {
        plugin.getAfkFishingService().cancelCast(event.getPlayer());
        plugin.getZoneManager().updatePlayerZone(event.getPlayer());
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        plugin.getAfkFishingService().cancelCast(event.getEntity());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        plugin.getAfkFishingService().cancelCast(player);
        plugin.getZoneManager().clearPlayerZone(player.getUniqueId());
        plugin.getVaultStorage().savePlayerData(player.getUniqueId());
    }
}
