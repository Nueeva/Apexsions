package com.apexsions.fishing.listener;

import com.apexsions.core.api.ApexsionsCoreProvider;
import com.apexsions.core.level.xp.XpSource;
import com.apexsions.fishing.ApexsionsFishing;
import com.apexsions.fishing.model.CatchType;
import com.apexsions.fishing.model.FishingEnvironment;
import com.apexsions.fishing.model.FishingSkill;
import com.apexsions.fishing.model.FishingZone;
import com.apexsions.fishing.service.FishingHudRenderer;
import com.apexsions.fishing.service.LootGenerator;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Input;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerInputEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class FishingListener implements Listener {

    private final ApexsionsFishing plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();
    private final Map<UUID, FishingHudRenderer.DanceDirection> lastDanceInputDir = new ConcurrentHashMap<>();

    public FishingListener(ApexsionsFishing plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        plugin.getVaultStorage().preloadPlayerAsync(player.getUniqueId());
        plugin.getZoneManager().updatePlayerZone(player);
        if (plugin.getSurgeService() != null) {
            plugin.getSurgeService().showBarToPlayer(player);
        }
        if (plugin.getDerbyService() != null) {
            plugin.getDerbyService().showBarToPlayer(player);
        }
        if (plugin.getBobberService() != null && plugin.isEnabled()) {
            org.bukkit.Bukkit.getScheduler().runTaskLater(plugin,
                    () -> plugin.getBobberService().revealAllActiveToJavaPlayer(player), 10L);
        }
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
                    plugin.getMinigameService().playRodCastVfx(player, rod);
                }
                var autoMode = plugin.getRodManager().getAutoMode(rod);
                boolean canAuto = plugin.getRodManager().canPlayerAutoCatch(player, rod);
                boolean autoEnabled = plugin.getAfkFishingService().isAutoFishingEnabled(player);
                if (event.getHook() != null && canAuto && autoEnabled) {
                    int bait = plugin.getVaultStorage().getStats(player.getUniqueId()).getVirtualBait();
                    if (bait <= 0) {
                        event.setCancelled(true);
                        event.getHook().remove();
                        player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 0.8f);
                        player.sendMessage(plugin.prefixedMessage("<red>Kuota umpan kosong.</red> <gray>Auto-Catch butuh kuota umpan virtual (<yellow>/fish bait</yellow>), atau matikan lewat <yellow>/autofish off</yellow> untuk main manual.</gray>"));
                        return;
                    }
                    plugin.getAfkFishingService().registerCast(player, event.getHook(), rod);
                    if (plugin.getBobberService() != null) {
                        plugin.getBobberService().attachBobber(player, event.getHook(), rod);
                    }
                } else if (event.getHook() != null) {
                    plugin.getMinigameService().registerManualHook(player, event.getHook(), rod);
                    if (plugin.getCustomLiquidBobberService() != null) {
                        plugin.getCustomLiquidBobberService().registerHook(player, event.getHook(), rod);
                    }
                    if (plugin.getBobberService() != null) {
                        plugin.getBobberService().attachBobber(player, event.getHook(), rod);
                    }
                    if (plugin.getTutorialService() != null) {
                        plugin.getTutorialService().promptOnFirstCast(player);
                    }
                    if (plugin.getGuideService() != null) {
                        plugin.getGuideService().tryTriggerStep(player, com.apexsions.fishing.service.FishingGuideService.STEP_CAST);
                    }
                    FishingZone zone = plugin.getZoneManager().getZoneAt(event.getHook().getLocation());
                    if (zone == null) {
                        zone = plugin.getZoneManager().getZoneAt(player.getLocation());
                    }
                    if (autoMode == com.apexsions.fishing.model.AutoCatchMode.RANK_HYBRID && !canAuto && autoEnabled) {
                        String rankLbl = com.apexsions.fishing.service.AutoCatchRodManager.formatRequiredRankLabel(
                                plugin.getRodManager().getAutofishPermission(rod));
                        player.sendActionBar(mm.deserialize("<gold>Hybrid:</gold> <gray>Auto-Fish terbuka mulai Rank <yellow>" + rankLbl
                                + "</yellow> <dark_gray>|</dark_gray> <aqua>Mode Manual Fisch Aktif</aqua></gray>"));
                    } else if (zone != null && plugin.getConfig().getBoolean("settings.zones.show-zone-actionbar", true)) {
                        int anglers = plugin.getZoneManager().countCommunityAnglersAt(event.getHook().getLocation());
                        String auraTag = anglers >= 2
                                ? " <dark_gray>|</dark_gray> <green>Aura +" + (int) Math.round(plugin.getZoneManager().getCommunityAuraBonus(event.getHook().getLocation()) * 100) + "% (" + anglers + ")</green>"
                                : "";
                        player.sendActionBar(mm.deserialize("<#38bdf8>Zona</#38bdf8> ")
                                .append(mm.deserialize(zone.getDisplayName()))
                                .append(mm.deserialize(" <dark_gray>|</dark_gray> <yellow>Rate x" + zone.getRateMultiplier()
                                        + "</yellow> <dark_gray>|</dark_gray> <gold>Rarity x" + zone.getRarityMultiplier() + "</gold>" + auraTag)));
                    } else if (canAuto && !autoEnabled) {
                        player.sendActionBar(mm.deserialize("<gray>Auto-Catch: <red>NONAKTIF</red> <dark_gray>|</dark_gray> <aqua>Klik Kiri / Shift: Shake</aqua></gray>"));
                    } else if (autoMode == com.apexsions.fishing.model.AutoCatchMode.MANUAL_ONLY && plugin.getRodManager().isCustomRod(rod)) {
                        player.sendActionBar(mm.deserialize("<light_purple>Fisch Eksklusif:</light_purple> <gray>Klik Kiri / Shift untuk <yellow>Shake</yellow>!</gray>"));
                    } else if (plugin.getMinigameService().isEnabled()) {
                        player.sendActionBar(mm.deserialize("<aqua>Fisch:</aqua> <gray>Klik Kiri / Shift untuk <yellow>Shake</yellow> agar cepat menyambar!</gray>"));
                    }
                }
            }

            case BITE -> {
                if (plugin.getBobberService() != null) {
                    plugin.getBobberService().onBiteBurst(player);
                }
                if (plugin.getRodManager().canPlayerAutoCatch(player, rod)
                        && plugin.getAfkFishingService().isAutoFishingEnabled(player)
                        && event.getHook() != null) {
                    plugin.getAfkFishingService().triggerBiteCatch(player, event.getHook(), rod);
                } else if (event.getHook() != null && plugin.getMinigameService().isEnabled()) {
                    plugin.getMinigameService().clearManualHook(player.getUniqueId());
                    if (plugin.getMinigameService().hasAutoReelEnchant(rod)) {
                        // Custom Enchant 'AutoReel' assists the bite by engaging Fisch Minigame directly!
                        FishingZone zone = plugin.getZoneManager().getZoneAt(event.getHook().getLocation());
                        if (zone == null) zone = plugin.getZoneManager().getZoneAt(player.getLocation());
                        LootGenerator.CatchResult res = plugin.getLootGenerator().generateCatch(player, rod, zone);
                        if (res != null) {
                            event.getHook().remove();
                            player.playSound(player.getLocation(), Sound.ENTITY_FISHING_BOBBER_RETRIEVE, 0.85f, 1.4f);
                            plugin.getMinigameService().startMinigame(player, rod, zone, res);
                            return;
                        }
                    }
                    player.playSound(player.getLocation(), Sound.ENTITY_FISHING_BOBBER_RETRIEVE, 0.85f, 1.4f);
                    player.sendActionBar(mm.deserialize("<gold><bold>! SAMBAR !</bold></gold> <white>Klik Kanan sekarang untuk Reel Minigame!</white>"));
                }
            }

            case REEL_IN, IN_GROUND -> {
                plugin.getAfkFishingService().cancelCast(player);
                plugin.getMinigameService().clearManualHook(player.getUniqueId());
                if (plugin.getCustomLiquidBobberService() != null) {
                    plugin.getCustomLiquidBobberService().clearPlayerHooks(player.getUniqueId());
                }
                if (plugin.getBobberService() != null) {
                    plugin.getBobberService().removeBobber(player.getUniqueId());
                }
            }

            case FAILED_ATTEMPT -> {
                plugin.getAfkFishingService().cancelCast(player);
                plugin.getMinigameService().clearManualHook(player.getUniqueId());
                if (plugin.getBobberService() != null) {
                    org.bukkit.entity.FishHook eventHook = event.getHook();
                    if (plugin.isEnabled()) {
                        org.bukkit.Bukkit.getScheduler().runTask(plugin, () -> {
                            org.bukkit.entity.FishHook live = player.getFishHook();
                            boolean stillAlive = (eventHook != null && eventHook.isValid() && !eventHook.isDead())
                                    || (live != null && live.isValid() && !live.isDead());
                            if (!stillAlive) {
                                plugin.getBobberService().removeBobber(player.getUniqueId());
                            }
                        });
                    } else if (eventHook == null || !eventHook.isValid() || eventHook.isDead()) {
                        plugin.getBobberService().removeBobber(player.getUniqueId());
                    }
                }
            }

            case CAUGHT_FISH -> {
                plugin.getAfkFishingService().cancelCast(player);
                plugin.getMinigameService().clearManualHook(player.getUniqueId());
                if (plugin.getCustomLiquidBobberService() != null) {
                    plugin.getCustomLiquidBobberService().clearPlayerHooks(player.getUniqueId());
                }
                if (plugin.getBobberService() != null) {
                    plugin.getBobberService().removeBobber(player.getUniqueId());
                }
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
                    boolean skipJunkMinigame = plugin.getMinigameService().allowJunkInstantCatch()
                            && res.lootItem.getCatchType() == CatchType.JUNK;
                    if (res.lootItem.getCatchType() == CatchType.JUNK
                            && plugin.getVaultStorage().getStats(player.getUniqueId()).isAutoTrashJunk()) {
                        caughtEntity.remove();
                        player.sendActionBar(mm.deserialize("<dark_gray>[Sampah Dibuang]</dark_gray> ")
                                .append(mm.deserialize(res.lootItem.getDisplayName())));
                        return;
                    }
                    if (plugin.getMinigameService().isEnabled() && !skipJunkMinigame) {
                        event.setCancelled(true);
                        org.bukkit.Location catchLoc = caughtEntity.getLocation().clone();
                        caughtEntity.remove();
                        if (event.getHook() != null && event.getHook().isValid()) {
                            event.getHook().remove();
                        }
                        plugin.getMinigameService().startMinigame(player, rod, zone, res, FishingEnvironment.WATER, catchLoc);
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
                        var stats = plugin.getVaultStorage().getStats(player.getUniqueId());
                        stats.recordCatch(
                                res.lootItem.getId(),
                                res.lootItem.getDisplayName(),
                                res.weightKg,
                                res.isSecret
                        );
                        boolean precCut = plugin.getRodManager().hasAugment(rod, com.apexsions.fishing.model.RodAugment.PRECISION_CUTTING);
                        double entMult = 1.0 + FishingSkill.ENTROPY_HARVESTER.getTotalBonus(stats.getSkillLevel(FishingSkill.ENTROPY_HARVESTER.getId()));
                        if (plugin.getGearService() != null) entMult += plugin.getGearService().getPlayerSetBonus(player).entropyBonus();
                        if (plugin.getTotemService() != null) entMult += plugin.getTotemService().getTotemBonusAt(player.getLocation()).entropyBonus();
                        long gainedEnt = Math.round(LootGenerator.calculateCatchEntropy(res.lootItem.getRarity(), precCut) * entMult);
                        stats.addEntropy(gainedEnt);
                        plugin.getVaultStorage().savePlayerData(player.getUniqueId());
                        if (plugin.getDerbyService() != null) {
                            plugin.getDerbyService().recordCatch(player, res.lootItem.getRarity(), res.weightKg);
                        }
                        if (plugin.getTutorialService() != null) {
                            plugin.getTutorialService().promptOnFirstCatch(player);
                        }
                        if (plugin.getGuideService() != null) {
                            plugin.getGuideService().tryTriggerStep(player, com.apexsions.fishing.service.FishingGuideService.STEP_CATCH);
                        }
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
            double xpMult = 1.0 + FishingSkill.EXPERIENCED_ANGLER.getTotalBonus(
                    plugin.getVaultStorage().getStats(player.getUniqueId()).getSkillLevel(FishingSkill.EXPERIENCED_ANGLER.getId()));
            if (plugin.getGearService() != null) xpMult += plugin.getGearService().getPlayerSetBonus(player).xpBonus();
            extraXp = Math.round(extraXp * xpMult);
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

    // Fisch Shake & Active Minigame pull handlers (Java click/sneak + Bedrock tap/crouch)

    /**
     * Runs at LOWEST priority so WorldEdit's navigation-wand cannot hijack Fishfinder Radar (COMPASS CMD 2201).
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onFishfinderInteract(PlayerInteractEvent event) {
        ItemStack heldItem = event.getItem();
        if (heldItem == null || plugin.getGearService() == null) return;
        if (!com.apexsions.fishing.service.FishingGearService.FISHFINDER_ID.equals(plugin.getGearService().identifyGearId(heldItem))) {
            return;
        }
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK
                && action != Action.LEFT_CLICK_AIR && action != Action.LEFT_CLICK_BLOCK) {
            return;
        }
        event.setCancelled(true);
        event.setUseInteractedBlock(org.bukkit.event.Event.Result.DENY);
        event.setUseItemInHand(org.bukkit.event.Event.Result.DENY);
        if (action == Action.RIGHT_CLICK_AIR || action == Action.RIGHT_CLICK_BLOCK) {
            plugin.getGearService().openFishfinderRadar(event.getPlayer());
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        if (plugin.getMinigameService().hasActiveMinigame(player.getUniqueId())) {
            event.setCancelled(true);
            event.setUseItemInHand(org.bukkit.event.Event.Result.DENY);
            plugin.getMinigameService().triggerPull(player);
            return;
        }
        Action action = event.getAction();
        ItemStack heldItem = event.getItem();
        if (action == Action.RIGHT_CLICK_AIR || action == Action.RIGHT_CLICK_BLOCK) {
            // V5.9 Fish Trap placement (BARREL CMD 2202)
            if (action == Action.RIGHT_CLICK_BLOCK && event.getClickedBlock() != null
                    && heldItem != null && plugin.getTrapService() != null
                    && plugin.getTrapService().isTrapItem(heldItem)) {
                event.setCancelled(true);
                event.setUseItemInHand(org.bukkit.event.Event.Result.DENY);
                plugin.getTrapService().tryPlaceTrap(player, event.getClickedBlock(), heldItem);
                return;
            }
            // V5.9 Fishing Totem activation (Shift + Right-Click top block with Fishing Rod)
            if (action == Action.RIGHT_CLICK_BLOCK && event.getClickedBlock() != null
                    && player.isSneaking() && heldItem != null && heldItem.getType() == Material.FISHING_ROD
                    && plugin.getTotemService() != null
                    && plugin.getTotemService().tryActivateTotem(player, event.getClickedBlock())) {
                event.setCancelled(true);
                event.setUseItemInHand(org.bukkit.event.Event.Result.DENY);
                return;
            }
        }
        if ((action == Action.RIGHT_CLICK_AIR || action == Action.RIGHT_CLICK_BLOCK)
                && plugin.getCustomLiquidBobberService() != null
                && plugin.getCustomLiquidBobberService().hasBitingCustomHook(player.getUniqueId())) {
            ItemStack rod = player.getInventory().getItemInMainHand();
            if (rod.getType() != Material.FISHING_ROD) {
                rod = player.getInventory().getItemInOffHand();
            }
            if (plugin.getCustomLiquidBobberService().tryReelCustomBite(player, rod)) {
                event.setCancelled(true);
                event.setUseItemInHand(org.bukkit.event.Event.Result.DENY);
                return;
            }
        }
        if (action == Action.LEFT_CLICK_AIR || action == Action.LEFT_CLICK_BLOCK) {
            plugin.getMinigameService().tryShake(player);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerInput(PlayerInputEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();
        if (!plugin.getMinigameService().isDirectionDanceActive(uuid)) {
            lastDanceInputDir.remove(uuid);
            return;
        }
        Input input = event.getInput();
        FishingHudRenderer.DanceDirection dir = null;
        if (input.isForward() && !input.isBackward()) {
            dir = FishingHudRenderer.DanceDirection.UP;
        } else if (input.isBackward() && !input.isForward()) {
            dir = FishingHudRenderer.DanceDirection.DOWN;
        } else if (input.isLeft() && !input.isRight()) {
            dir = FishingHudRenderer.DanceDirection.LEFT;
        } else if (input.isRight() && !input.isLeft()) {
            dir = FishingHudRenderer.DanceDirection.RIGHT;
        }
        if (dir == null) {
            lastDanceInputDir.remove(uuid);
            return;
        }
        FishingHudRenderer.DanceDirection prev = lastDanceInputDir.put(uuid, dir);
        if (prev != dir) {
            plugin.getMinigameService().handleDirectionalInput(player, dir);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerToggleSneak(PlayerToggleSneakEvent event) {
        if (event.isSneaking()) {
            Player player = event.getPlayer();
            if (plugin.getMinigameService().hasActiveMinigame(player.getUniqueId())) {
                plugin.getMinigameService().triggerPull(player);
                return;
            }
            plugin.getMinigameService().tryShake(player);
        }
    }

    // AFK fishing & active minigame cancellation guards

    private void cancelActiveFishing(Player player, @Nullable String minigameCancelReason) {
        java.util.UUID uuid = player.getUniqueId();
        plugin.getAfkFishingService().cancelCast(player);
        plugin.getMinigameService().clearManualHook(uuid);
        if (plugin.getMinigameService().hasActiveMinigame(uuid)) {
            plugin.getMinigameService().cancelSession(uuid, minigameCancelReason);
        }
        if (plugin.getCustomLiquidBobberService() != null) {
            plugin.getCustomLiquidBobberService().clearPlayerHooks(uuid);
        }
        lastDanceInputDir.remove(uuid);
        if (plugin.getBobberService() != null) {
            plugin.getBobberService().removeBobber(uuid);
        }
    }

    @EventHandler
    public void onItemHeldChange(PlayerItemHeldEvent event) {
        Player player = event.getPlayer();
        org.bukkit.inventory.PlayerInventory inv = player.getInventory();
        ItemStack nextItem = inv != null ? inv.getItem(event.getNewSlot()) : null;
        if (nextItem != null && nextItem.getType() == Material.FISHING_ROD) {
            // Switching between two fishing rods keeps the cast FishHook alive in Minecraft!
            // Cancel AFK/minigame for safety, but keep & refresh the 3D bobber instead of deleting it.
            java.util.UUID uuid = player.getUniqueId();
            plugin.getAfkFishingService().cancelCast(player);
            plugin.getMinigameService().clearManualHook(uuid);
            if (plugin.getMinigameService().hasActiveMinigame(uuid)) {
                plugin.getMinigameService().cancelSession(uuid, "<red>Tali terlepas! Joran diganti saat reel.</red>");
            }
            if (plugin.getBobberService() != null && plugin.isEnabled()) {
                org.bukkit.Bukkit.getScheduler().runTask(plugin, () -> {
                    org.bukkit.entity.FishHook live = player.getFishHook();
                    if (live != null && live.isValid() && !live.isDead()) {
                        plugin.getBobberService().attachBobber(player, live, nextItem);
                    } else {
                        plugin.getBobberService().removeBobber(uuid);
                    }
                });
            }
            return;
        }
        cancelActiveFishing(player, "<red>Tali terlepas! Joran diganti saat reel.</red>");
    }

    @EventHandler
    public void onSwapHand(PlayerSwapHandItemsEvent event) {
        cancelActiveFishing(event.getPlayer(), "<red>Tali terlepas! Tangan joran ditukar.</red>");
    }

    @EventHandler
    public void onDropItem(PlayerDropItemEvent event) {
        if (event.getItemDrop().getItemStack().getType() == Material.FISHING_ROD) {
            cancelActiveFishing(event.getPlayer(), "<red>Tali terlepas! Joran dijatuhkan.</red>");
            return;
        }
        if (plugin.getSpotService() != null) {
            plugin.getSpotService().handleChumDrop(event.getPlayer(), event.getItemDrop());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        boolean hasAfk = plugin.getAfkFishingService().hasActiveSession(player.getUniqueId());
        boolean hasMini = plugin.getMinigameService().hasActiveMinigame(player.getUniqueId());
        if (!hasAfk && !hasMini) return;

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
            if (hasMini) {
                plugin.getMinigameService().cancelSession(player.getUniqueId(), "<red>Tali terlepas saat memindahkan joran.</red>");
            }
        }
    }

    @EventHandler
    public void onTeleport(PlayerTeleportEvent event) {
        Player player = event.getPlayer();
        cancelActiveFishing(player, null);
        plugin.getZoneManager().updatePlayerZone(player);
    }

    @EventHandler
    public void onChangedWorld(PlayerChangedWorldEvent event) {
        Player player = event.getPlayer();
        cancelActiveFishing(player, null);
        plugin.getZoneManager().updatePlayerZone(player);
        if (plugin.getBobberService() != null && plugin.isEnabled()) {
            org.bukkit.Bukkit.getScheduler().runTaskLater(plugin,
                    () -> plugin.getBobberService().revealAllActiveToJavaPlayer(player), 5L);
        }
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        cancelActiveFishing(event.getEntity(), null);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        cancelActiveFishing(player, null);
        com.apexsions.fishing.service.FishLeapAnimator.flushAndCancelFor(player);
        plugin.getZoneManager().clearPlayerZone(player.getUniqueId());
        plugin.getVaultStorage().savePlayerData(player.getUniqueId());
    }
}
