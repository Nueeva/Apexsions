package com.apexsions.fishing;

import com.apexsions.fishing.command.FishingAreaCommand;
import com.apexsions.fishing.model.AutoCatchMode;
import com.apexsions.fishing.model.BobberCosmetic;
import com.apexsions.fishing.model.CatchType;
import com.apexsions.fishing.model.FishRarity;
import com.apexsions.fishing.model.FishingLootItem;
import com.apexsions.fishing.model.PlayerFishingStats;
import com.apexsions.fishing.service.AFKFishingService;
import com.apexsions.fishing.service.AutoCatchRodManager;
import com.apexsions.fishing.service.FishingBobberService;
import com.apexsions.fishing.service.FishingBountyService;
import com.apexsions.fishing.service.FishingDerbyService;
import com.apexsions.fishing.service.LootGenerator;
import com.apexsions.fishing.service.VaultStorageManager;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class HybridAutofishAndEcosystemTest {

    @Test
    @DisplayName("rods.yml defines 3-class Hybrid Auto-Fish modes and permissions accurately")
    void rodsCatalogDeclaresHybridThreeClassModes() {
        InputStream stream = getClass().getClassLoader().getResourceAsStream("rods.yml");
        assertNotNull(stream, "rods.yml must exist on test classpath");
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(new InputStreamReader(stream, StandardCharsets.UTF_8));
        ConfigurationSection rods = cfg.getConfigurationSection("rods");
        assertNotNull(rods);

        assertEquals(AutoCatchMode.NATIVE, AutoCatchMode.fromConfig(rods.getString("standard_autocatch.auto-mode"), true));
        assertEquals(AutoCatchMode.NATIVE, AutoCatchMode.fromConfig(rods.getString("lucky_autocatch.auto-mode"), true));

        assertEquals(AutoCatchMode.RANK_HYBRID, AutoCatchMode.fromConfig(rods.getString("trident_rod.auto-mode"), false));
        assertEquals("apexsions.fishing.autofish.trident", rods.getString("trident_rod.autofish-permission"));

        assertEquals(AutoCatchMode.RANK_HYBRID, AutoCatchMode.fromConfig(rods.getString("rod_of_the_depths.auto-mode"), false));
        assertEquals("apexsions.fishing.autofish.depths", rods.getString("rod_of_the_depths.autofish-permission"));

        assertEquals(AutoCatchMode.MANUAL_ONLY, AutoCatchMode.fromConfig(rods.getString("destiny_rod.auto-mode"), false));
        assertEquals(AutoCatchMode.MANUAL_ONLY, AutoCatchMode.fromConfig(rods.getString("heavens_rod.auto-mode"), false));

        assertEquals(AutoCatchMode.RANK_HYBRID, AutoCatchMode.fromConfig(rods.getString("galaxy_astral_rod.auto-mode"), false));
        assertEquals("apexsions.fishing.autofish.galaxy", rods.getString("galaxy_astral_rod.autofish-permission"));
    }

    @Test
    @DisplayName("plugin.yml protects MANUAL_ONLY bypass and tiered donator perks with default: false")
    void pluginYmlDeclaresNonOpDefaultFalseForPerksAndBypass() {
        InputStream stream = getClass().getClassLoader().getResourceAsStream("plugin.yml");
        assertNotNull(stream);
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(new InputStreamReader(stream, StandardCharsets.UTF_8));

        assertEquals("false", String.valueOf(cfg.get("permissions.apexsions.fishing.autofish.bypass.default")));
        assertEquals("false", String.valueOf(cfg.get("permissions.apexsions.fishing.bait.save.50.default")));
        assertEquals("false", String.valueOf(cfg.get("permissions.apexsions.fishing.speed.25.default")));
        assertEquals("op", String.valueOf(cfg.get("permissions.apexsions.fishing.autofish.trident.default")));
        assertEquals("op", String.valueOf(cfg.get("permissions.apexsions.fishing.autofish.depths.default")));
        assertEquals("op", String.valueOf(cfg.get("permissions.apexsions.fishing.autofish.galaxy.default")));
    }

    @Test
    @DisplayName("Rank Bait Save, AFK Speed Bonus, and Tier Summary resolve highest unlocked tier")
    void rankPerksResolveHighestTier() {
        Player wanderer = mock(Player.class);
        assertEquals(0.0, AutoCatchRodManager.resolveBaitSaveChance(wanderer), 1e-6);
        assertEquals(0.0, AutoCatchRodManager.resolveAutofishSpeedBonus(wanderer), 1e-6);
        assertTrue(AutoCatchRodManager.resolveAutofishTierSummary(wanderer).contains("F2P"));

        Player ascendant = mock(Player.class);
        when(ascendant.hasPermission("apexsions.fishing.autofish.trident")).thenReturn(true);
        when(ascendant.hasPermission("apexsions.fishing.bait.save.10")).thenReturn(true);
        assertEquals(0.10, AutoCatchRodManager.resolveBaitSaveChance(ascendant), 1e-6);
        assertEquals(0.0, AutoCatchRodManager.resolveAutofishSpeedBonus(ascendant), 1e-6);
        assertTrue(AutoCatchRodManager.resolveAutofishTierSummary(ascendant).contains("Trident"));

        Player sions = mock(Player.class);
        when(sions.hasPermission("apexsions.fishing.autofish.depths")).thenReturn(true);
        when(sions.hasPermission("apexsions.fishing.bait.save.50")).thenReturn(true);
        when(sions.hasPermission("apexsions.fishing.speed.25")).thenReturn(true);
        assertEquals(0.50, AutoCatchRodManager.resolveBaitSaveChance(sions), 1e-6);
        assertEquals(0.25, AutoCatchRodManager.resolveAutofishSpeedBonus(sions), 1e-6);
        assertTrue(AutoCatchRodManager.resolveAutofishTierSummary(sions).contains("Penuh"));
    }

    @Test
    @DisplayName("AFK effective delay scales with Lure, Rank Speed, Zone Rate, and Community Aura with >= 3s floor")
    void afkDelayScalesAndRespectsSafetyFloor() {
        int base = AFKFishingService.computeEffectiveAutoDelaySeconds(18, 0, 0.0, 1.0, 0.0);
        assertEquals(18, base);

        int withLureAndSions = AFKFishingService.computeEffectiveAutoDelaySeconds(14, 3, 0.25, 1.35, 0.25);
        assertTrue(withLureAndSions < base, "Lure + Sions speed + Zone + Aura must accelerate auto delay");
        assertTrue(withLureAndSions >= 3, "Delay must never drop below 3s safety floor");

        int extremeClamp = AFKFishingService.computeEffectiveAutoDelaySeconds(4, 5, 0.50, 3.0, 0.25);
        assertEquals(3, extremeClamp);
    }

    @Test
    @DisplayName("Luck of the Sea III shrinks junk weight, boosts treasure/book odds, and Pity scales after 15 misses")
    void luckOfTheSeaAndPityFormulasWorkAccurately() {
        double[] base = LootGenerator.computeEffectiveCategoryWeights(55.0, 30.0, 15.0, 0, 0.0, 1.0);
        double[] lots3 = LootGenerator.computeEffectiveCategoryWeights(55.0, 30.0, 15.0, 3, 0.18, 1.0);
        double[] lots3Surge = LootGenerator.computeEffectiveCategoryWeights(55.0, 30.0, 15.0, 3, 0.18, 1.5);

        assertTrue(lots3[1] < base[1], "Luck of the Sea III must reduce junk weight");
        assertTrue(lots3[2] > base[2], "Luck of the Sea III must increase treasure/book weight");
        assertTrue(lots3Surge[2] > lots3[2], "Surge treasure multiplier must boost treasure further");
        assertTrue(lots3[1] >= 3.0, "Junk floor prevents division by zero or negative weights");

        assertEquals(1.0, LootGenerator.calculatePityRareMultiplier(15), 1e-6);
        assertTrue(LootGenerator.calculatePityRareMultiplier(25) > 1.35);
        assertEquals(2.0, LootGenerator.calculatePityRareMultiplier(100), 1e-6);
    }

    @Test
    @DisplayName("Derby points scale strictly with rarity and cap weight contribution")
    void derbyScoringOrdersByRarity() {
        int common = FishingDerbyService.calculateCatchPoints(FishRarity.COMMON, 2.0);
        int rare = FishingDerbyService.calculateCatchPoints(FishRarity.RARE, 20.0);
        int secret = FishingDerbyService.calculateCatchPoints(FishRarity.SECRET, 1500.0);
        assertTrue(common < rare && rare < secret);
        assertEquals(650 + 250, secret, "Weight bonus should cap cleanly at +250 pts");
    }

    @Test
    @DisplayName("Daily Bounties generate 3 deterministic contracts per date across tiers")
    void dailyBountiesDeterministicPerDate() {
        List<FishingLootItem> pool = List.of(
                new FishingLootItem("f_c1", Material.COD, "C1", FishRarity.COMMON, CatchType.FISH, 20, 1, 5, 80, "", 3009),
                new FishingLootItem("f_u1", Material.SALMON, "U1", FishRarity.UNCOMMON, CatchType.FISH, 10, 2, 8, 250, "", 3014),
                new FishingLootItem("f_r1", Material.COD, "R1", FishRarity.RARE, CatchType.FISH, 4, 15, 65, 1200, "", 3002),
                new FishingLootItem("f_e1", Material.SALMON, "E1", FishRarity.EPIC, CatchType.FISH, 1, 40, 140, 4200, "", 3004)
        );
        LocalDate d1 = LocalDate.of(2026, 12, 13);
        var b1a = FishingBountyService.generateBountiesForDate(d1, pool);
        var b1b = FishingBountyService.generateBountiesForDate(d1, pool);

        assertEquals(3, b1a.size());
        assertEquals(b1a.get(0).claimKey(), b1b.get(0).claimKey());
        assertEquals(b1a.get(1).targetFish().getId(), b1b.get(1).targetFish().getId());
        assertTrue(b1a.get(1).minWeightKg() > 0.0, "Tier 2 Rare bounty requires minimum weight");
        assertEquals("f_e1", b1a.get(2).targetFish().getId());
    }

    @Test
    @DisplayName("PlayerFishingStats tracks contextual tutorials, pity counter, combo streak, and bounties")
    void playerStatsTracksRetentionFields() {
        PlayerFishingStats stats = new PlayerFishingStats(UUID.randomUUID());
        assertTrue(stats.completeTutorial("first_cast"));
        assertFalse(stats.completeTutorial("first_cast"), "Completed tutorial must never trigger twice");
        assertTrue(stats.hasCompletedTutorial("first_cast"));

        stats.recordPityOutcome(FishRarity.COMMON);
        stats.recordPityOutcome(FishRarity.UNCOMMON);
        assertEquals(2, stats.getPityCounter());
        stats.recordPityOutcome(FishRarity.RARE);
        assertEquals(0, stats.getPityCounter());

        stats.incrementComboStreak();
        stats.incrementComboStreak();
        assertEquals(2, stats.getComboStreak());
        stats.resetComboStreak();
        assertEquals(0, stats.getComboStreak());

        stats.markBountyClaimed("2026-12-13:0");
        assertTrue(stats.hasClaimedBounty("2026-12-13:0"));
    }

    @Test
    @DisplayName("/fishingarea boost updates radius and multipliers safely in config")
    void fishingAreaBoostSubcommandsUpdateConfig() {
        ApexsionsFishing plugin = mock(ApexsionsFishing.class);
        FileConfiguration cfg = new YamlConfiguration();
        cfg.set("fishing-area.boost.enabled", true);
        cfg.set("fishing-area.boost.radius", 45);
        when(plugin.getConfig()).thenReturn(cfg);
        when(plugin.prefixedMessage(anyString())).thenReturn(Component.text("msg"));

        CommandSender admin = mock(CommandSender.class);
        when(admin.hasPermission("apexsions.fishing.admin")).thenReturn(true);

        FishingAreaCommand cmd = new FishingAreaCommand(plugin);
        Command bukkitCmd = mock(Command.class);

        assertTrue(cmd.onCommand(admin, bukkitCmd, "fishingarea", new String[]{"boost", "radius", "60"}));
        assertEquals(60, cfg.getInt("fishing-area.boost.radius"));

        assertTrue(cmd.onCommand(admin, bukkitCmd, "fishingarea", new String[]{"boost", "set", "rarity", "1.75"}));
        assertEquals(1.75, cfg.getDouble("fishing-area.boost.rarity-multiplier"), 1e-6);

        assertTrue(cmd.onCommand(admin, bukkitCmd, "fishingarea", new String[]{"boost", "toggle"}));
        assertFalse(cfg.getBoolean("fishing-area.boost.enabled"));
        verify(plugin, times(3)).saveConfig();
    }

    @Test
    @DisplayName("10 Fisch-style 3D Bobbers have unique CMDs, AUTO rod mapping, and unlock rules")
    void cosmeticBobbersMapToRodsAndUnlockCleanly() {
        assertEquals(10, BobberCosmetic.values().length);
        java.util.Set<Integer> cmds = new java.util.HashSet<>();
        for (BobberCosmetic b : BobberCosmetic.values()) {
            assertTrue(b.getCustomModelData() >= 2101 && b.getCustomModelData() <= 2110);
            assertTrue(cmds.add(b.getCustomModelData()), "Duplicate bobber CMD: " + b.getCustomModelData());
        }
        assertEquals(BobberCosmetic.FROST_STAR, BobberCosmetic.forRodId("heavens_rod"));
        assertEquals(BobberCosmetic.GHOST_LANTERN, BobberCosmetic.forRodId("rod_of_the_depths"));
        assertEquals(BobberCosmetic.ATLANTEAN, BobberCosmetic.forRodId("trident_rod"));
        assertEquals(BobberCosmetic.HALO_PEARL, BobberCosmetic.forRodId("destiny_rod"));
        assertEquals(BobberCosmetic.AQUA_ORB, BobberCosmetic.forRodId("unknown_rod"));

        PlayerFishingStats stats = new PlayerFishingStats(UUID.randomUUID());
        Player regular = mock(Player.class);
        assertTrue(BobberCosmetic.AQUA_ORB.isUnlockedFor(regular, stats));
        assertFalse(BobberCosmetic.BLACK_HOLE.isUnlockedFor(regular, stats));

        Player archon = mock(Player.class);
        when(archon.hasPermission("apexsions.rank.archon")).thenReturn(true);
        assertTrue(BobberCosmetic.BLACK_HOLE.isUnlockedFor(archon, stats));

        stats.unlockBobber("black_hole");
        stats.setSelectedBobber("black_hole");
        assertTrue(BobberCosmetic.BLACK_HOLE.isUnlockedFor(regular, stats));
        assertEquals("black_hole", stats.getSelectedBobber());
    }

    @Test
    @DisplayName("FishingBobberService defers ItemDisplay spawn 1 tick when FishHook.isValid() is false during PlayerFishEvent")
    @SuppressWarnings("unchecked")
    void bobberServiceDefersSpawnDuringPlayerFishEventAndMountsBlackHole() {
        UUID playerUuid = UUID.randomUUID();
        ApexsionsFishing plugin = mock(ApexsionsFishing.class);
        VaultStorageManager vault = mock(VaultStorageManager.class);
        PlayerFishingStats stats = new PlayerFishingStats(playerUuid);
        stats.unlockBobber("black_hole");
        stats.setSelectedBobber("black_hole");
        when(plugin.isEnabled()).thenReturn(true);
        when(plugin.getVaultStorage()).thenReturn(vault);
        when(vault.getStats(playerUuid)).thenReturn(stats);
        when(plugin.getLogger()).thenReturn(java.util.logging.Logger.getLogger("test"));

        Player player = mock(Player.class);
        when(player.getUniqueId()).thenReturn(playerUuid);
        when(player.isOnline()).thenReturn(true);
        when(player.getName()).thenReturn("NuevaID");

        org.bukkit.World world = mock(org.bukkit.World.class);
        org.bukkit.Location loc = new org.bukkit.Location(world, 529.0, 105.0, 480.0);
        org.bukkit.entity.FishHook hook = mock(org.bukkit.entity.FishHook.class);
        when(hook.getWorld()).thenReturn(world);
        when(hook.getLocation()).thenReturn(loc);
        when(hook.isDead()).thenReturn(false);
        // Simulate Paper PlayerFishEvent (State.FISHING): isValid() is FALSE during callback, TRUE next tick!
        java.util.concurrent.atomic.AtomicBoolean hookAddedToWorld = new java.util.concurrent.atomic.AtomicBoolean(false);
        when(hook.isValid()).thenAnswer(inv -> hookAddedToWorld.get());

        org.bukkit.entity.ItemDisplay spawnedDisplay = mock(org.bukkit.entity.ItemDisplay.class);
        when(spawnedDisplay.isValid()).thenReturn(true);
        when(world.spawn(any(org.bukkit.Location.class), eq(org.bukkit.entity.ItemDisplay.class), any(java.util.function.Consumer.class)))
                .thenReturn(spawnedDisplay);

        java.util.List<Runnable> scheduled = new java.util.ArrayList<>();
        org.bukkit.scheduler.BukkitScheduler scheduler = mock(org.bukkit.scheduler.BukkitScheduler.class);
        when(scheduler.runTask(eq(plugin), any(Runnable.class))).thenAnswer(inv -> {
            scheduled.add(inv.getArgument(1));
            return mock(org.bukkit.scheduler.BukkitTask.class);
        });

        try (var bukkitMock = org.mockito.Mockito.mockStatic(org.bukkit.Bukkit.class)) {
            bukkitMock.when(org.bukkit.Bukkit::getScheduler).thenReturn(scheduler);

            FishingBobberService service = new FishingBobberService(plugin);
            service.attachBobber(player, hook, null);

            // Should NOT have spawned yet while hook.isValid() == false, must have scheduled 1-tick task
            verify(world, never()).spawn(any(org.bukkit.Location.class), eq(org.bukkit.entity.ItemDisplay.class), any(java.util.function.Consumer.class));
            assertEquals(1, scheduled.size());

            // Now Paper adds FishHook to world -> next tick fires
            hookAddedToWorld.set(true);
            scheduled.get(0).run();

            verify(world, times(1)).spawn(any(org.bukkit.Location.class), eq(org.bukkit.entity.ItemDisplay.class), any(java.util.function.Consumer.class));
            assertTrue(service.hasActiveBobber(playerUuid));

            // Reel-in removes display cleanly
            service.removeBobber(playerUuid);
            verify(spawnedDisplay, times(1)).remove();
            assertFalse(service.hasActiveBobber(playerUuid));
        }
    }

    @Test
    @DisplayName("Bobber scale stays compact, self-healing re-mounts live hooks, and rare catches notify by tier")
    @SuppressWarnings("unchecked")
    void bobberScaleSelfHealingAndRarityNotificationsWork() {
        // 1. Verify compact non-oversized ItemDisplay scales for every cosmetic bobber
        for (BobberCosmetic c : BobberCosmetic.values()) {
            float scale = FishingBobberService.resolveDisplayScale(c);
            assertTrue(scale >= 0.60f && scale <= 0.72f, "Compact bobber scale out of bounds for " + c + ": " + scale);
        }
        assertEquals(0.66f, FishingBobberService.resolveDisplayScale(BobberCosmetic.BLACK_HOLE), 1e-4f);

        // 2. Verify self-healing re-mounts bobber whenever a player's FishHook stays alive in water
        UUID playerUuid = UUID.randomUUID();
        ApexsionsFishing plugin = mock(ApexsionsFishing.class);
        VaultStorageManager vault = mock(VaultStorageManager.class);
        PlayerFishingStats stats = new PlayerFishingStats(playerUuid);
        stats.unlockBobber("black_hole");
        stats.setSelectedBobber("black_hole");
        FileConfiguration cfg = new YamlConfiguration();
        cfg.set("settings.broadcasts.secret-catch", true);
        cfg.set("settings.broadcasts.legendary-catch", true);
        cfg.set("settings.broadcasts.epic-personal-notify", true);
        when(plugin.isEnabled()).thenReturn(true);
        when(plugin.getVaultStorage()).thenReturn(vault);
        when(vault.getStats(playerUuid)).thenReturn(stats);
        when(plugin.getConfig()).thenReturn(cfg);
        when(plugin.getMessagePrefix()).thenReturn("<aqua>Apexsions Fishing</aqua> ");
        when(plugin.getLogger()).thenReturn(java.util.logging.Logger.getLogger("test"));

        Player player = mock(Player.class);
        when(player.getUniqueId()).thenReturn(playerUuid);
        when(player.isOnline()).thenReturn(true);
        when(player.isDead()).thenReturn(false);
        when(player.getName()).thenReturn("NuevaID");
        org.bukkit.inventory.PlayerInventory inv = mock(org.bukkit.inventory.PlayerInventory.class);
        org.bukkit.inventory.ItemStack vanillaRod = mock(org.bukkit.inventory.ItemStack.class);
        when(vanillaRod.getType()).thenReturn(Material.FISHING_ROD);
        when(inv.getItemInMainHand()).thenReturn(vanillaRod);
        when(player.getInventory()).thenReturn(inv);

        org.bukkit.World world = mock(org.bukkit.World.class);
        org.bukkit.Location loc = new org.bukkit.Location(world, -34.0, -60.0, -37.0);
        when(player.getLocation()).thenReturn(loc);
        when(world.getPlayers()).thenReturn(List.of(player));

        org.bukkit.entity.FishHook liveHook = mock(org.bukkit.entity.FishHook.class);
        when(liveHook.isValid()).thenReturn(true);
        when(liveHook.isDead()).thenReturn(false);
        when(liveHook.getWorld()).thenReturn(world);
        when(liveHook.getLocation()).thenReturn(loc);
        when(player.getFishHook()).thenReturn(liveHook);

        org.bukkit.entity.ItemDisplay healedDisplay = mock(org.bukkit.entity.ItemDisplay.class);
        when(healedDisplay.isValid()).thenReturn(true);
        when(world.spawn(any(org.bukkit.Location.class), eq(org.bukkit.entity.ItemDisplay.class), any(java.util.function.Consumer.class)))
                .thenReturn(healedDisplay);

        try (var bukkitMock = org.mockito.Mockito.mockStatic(org.bukkit.Bukkit.class)) {
            bukkitMock.when(org.bukkit.Bukkit::getOnlinePlayers).thenAnswer(inv2 -> List.of(player));

            FishingBobberService bobberService = new FishingBobberService(plugin);
            assertFalse(bobberService.hasActiveBobber(playerUuid));
            bobberService.reconcileOnlineHooks();
            assertTrue(bobberService.hasActiveBobber(playerUuid), "Self-healing must mount bobber on live hook");

            // 3. Verify rarity notifications: SECRET + LEGENDARY broadcast globally, EPIC sends personal alert
            AFKFishingService afkService = new AFKFishingService(plugin);
            FishingLootItem secretFish = new FishingLootItem("s1", Material.COD, "<red>Leviathan</red>", FishRarity.SECRET, CatchType.FISH, 1, 50, 90, 9000, "", 3005);
            FishingLootItem legFish = new FishingLootItem("l1", Material.COD, "<gold>Golden Koi</gold>", FishRarity.LEGENDARY, CatchType.FISH, 2, 20, 40, 3000, "", 3001);
            FishingLootItem epicFish = new FishingLootItem("e1", Material.COD, "<light_purple>Abyssal Snapper</light_purple>", FishRarity.EPIC, CatchType.FISH, 5, 10, 20, 1000, "", 3003);

            afkService.notifyRareCatch(player, new LootGenerator.CatchResult(mock(org.bukkit.inventory.ItemStack.class), secretFish, 88.5, true, true));
            afkService.notifyRareCatch(player, new LootGenerator.CatchResult(mock(org.bukkit.inventory.ItemStack.class), legFish, 31.2, false, true));
            afkService.notifyRareCatch(player, new LootGenerator.CatchResult(mock(org.bukkit.inventory.ItemStack.class), epicFish, 14.0, false, true));

            bukkitMock.verify(() -> org.bukkit.Bukkit.broadcast(any(Component.class)), times(2));
            verify(player, times(1)).sendMessage(any(Component.class));
        }
    }

    @Test
    @DisplayName("Auto-Trash is F2P, Auto-Sell overflow requires Sovereign+ permission, and protects Legendary/Secret fish")
    void autoTrashAndOverflowAutoSellRulesWork() {
        InputStream stream = getClass().getClassLoader().getResourceAsStream("plugin.yml");
        assertNotNull(stream);
        YamlConfiguration pluginYml = YamlConfiguration.loadConfiguration(new InputStreamReader(stream, StandardCharsets.UTF_8));
        assertEquals("false", String.valueOf(pluginYml.get("permissions.apexsions.fishing.autosell.overflow.default")));

        PlayerFishingStats stats = new PlayerFishingStats(UUID.randomUUID());
        assertFalse(stats.isAutoTrashJunk());
        assertFalse(stats.isAutoSellOverflow());
        stats.setAutoTrashJunk(true);
        stats.setAutoSellOverflow(true);
        assertTrue(stats.isAutoTrashJunk());
        assertTrue(stats.isAutoSellOverflow());

        ApexsionsFishing plugin = mock(ApexsionsFishing.class);
        AFKFishingService afk = new AFKFishingService(plugin);
        Player f2p = mock(Player.class);
        assertFalse(afk.canAutoSellOverflow(f2p));

        Player sovereign = mock(Player.class);
        when(sovereign.hasPermission(AFKFishingService.PERM_AUTO_SELL_OVERFLOW)).thenReturn(true);
        assertTrue(afk.canAutoSellOverflow(sovereign));

        FishingLootItem common = new FishingLootItem("c1", Material.COD, "Common", FishRarity.COMMON, CatchType.FISH, 20, 1, 5, 100, "", 3009);
        FishingLootItem epic = new FishingLootItem("e1", Material.COD, "Epic", FishRarity.EPIC, CatchType.FISH, 4, 10, 20, 1000, "", 3003);
        FishingLootItem legendary = new FishingLootItem("l1", Material.COD, "Leg", FishRarity.LEGENDARY, CatchType.FISH, 2, 20, 40, 3000, "", 3001);
        FishingLootItem secret = new FishingLootItem("s1", Material.COD, "Sec", FishRarity.SECRET, CatchType.FISH, 1, 50, 90, 9000, "", 3005);

        assertFalse(AFKFishingService.isProtectedFromAutoSell(new LootGenerator.CatchResult(mock(org.bukkit.inventory.ItemStack.class), common, 2.0, false, true)));
        assertFalse(AFKFishingService.isProtectedFromAutoSell(new LootGenerator.CatchResult(mock(org.bukkit.inventory.ItemStack.class), epic, 15.0, false, true)));
        assertTrue(AFKFishingService.isProtectedFromAutoSell(new LootGenerator.CatchResult(mock(org.bukkit.inventory.ItemStack.class), legendary, 30.0, false, true)));
        assertTrue(AFKFishingService.isProtectedFromAutoSell(new LootGenerator.CatchResult(mock(org.bukkit.inventory.ItemStack.class), secret, 75.0, true, true)));
    }

    @Test
    @DisplayName("/fish bobber give <player> <bobber_id> unlocks cosmetic bobber from console and saves stats")
    void fishBobberGiveUnlocksCosmeticFromConsole() {
        UUID playerUuid = UUID.randomUUID();
        ApexsionsFishing plugin = mock(ApexsionsFishing.class);
        VaultStorageManager vault = mock(VaultStorageManager.class);
        PlayerFishingStats stats = new PlayerFishingStats(playerUuid);
        when(plugin.getVaultStorage()).thenReturn(vault);
        when(vault.getStats(playerUuid)).thenReturn(stats);
        when(plugin.getMessagePrefix()).thenReturn("<aqua>Apexsions Fishing</aqua> ");
        when(plugin.prefixedMessage(anyString())).thenReturn(Component.text("msg"));

        Player buyer = mock(Player.class);
        when(buyer.getUniqueId()).thenReturn(playerUuid);
        when(buyer.getName()).thenReturn("NuevaID");
        when(buyer.isOnline()).thenReturn(true);

        CommandSender console = mock(CommandSender.class);
        when(console.hasPermission("apexsions.fishing.admin")).thenReturn(true);
        Command cmd = mock(Command.class);
        when(cmd.getName()).thenReturn("fish");

        try (var bukkitMock = org.mockito.Mockito.mockStatic(org.bukkit.Bukkit.class)) {
            bukkitMock.when(() -> org.bukkit.Bukkit.getPlayerExact("NuevaID")).thenReturn(buyer);
            bukkitMock.when(org.bukkit.Bukkit::getOnlinePlayers).thenAnswer(inv -> List.of(buyer));

            com.apexsions.fishing.command.FishCommand handler = new com.apexsions.fishing.command.FishCommand(plugin);
            assertFalse(stats.hasUnlockedBobber("black_hole"));
            assertTrue(handler.onCommand(console, cmd, "fish", new String[]{"bobber", "give", "NuevaID", "black_hole"}));
            assertTrue(stats.hasUnlockedBobber("black_hole"));
            verify(vault, times(1)).savePlayerData(playerUuid);
            verify(buyer, times(1)).sendMessage(any(Component.class));
        }
    }

    @Test
    @DisplayName("V5.3 RodShopGUI pagination (14/page), Bobber expansion mapping, and live rods.yml missing-rod merge")
    void v53RodShopPaginationAndCatalogMerge(@org.junit.jupiter.api.io.TempDir java.nio.file.Path tempDir) throws Exception {
        assertEquals(1, com.apexsions.fishing.gui.RodShopGUI.computeTotalPages(14, 14));
        assertEquals(2, com.apexsions.fishing.gui.RodShopGUI.computeTotalPages(15, 14));
        List<Integer> sample = java.util.stream.IntStream.rangeClosed(1, 15).boxed().toList();
        assertEquals(14, com.apexsions.fishing.gui.RodShopGUI.slicePage(sample, 0, 14).size());
        assertEquals(List.of(15), com.apexsions.fishing.gui.RodShopGUI.slicePage(sample, 1, 14));

        // Verify thematic AUTO bobber mapping for V5.3 expansion rods
        assertEquals(BobberCosmetic.BLACK_HOLE, BobberCosmetic.forRodId("galaxy_astral_rod"));
        assertEquals(BobberCosmetic.BLACK_HOLE, BobberCosmetic.forRodId("stellar_nebula_rod"));
        assertEquals(BobberCosmetic.CLOVER_COIN, BobberCosmetic.forRodId("verdant_earth_rod"));
        assertEquals(BobberCosmetic.SAKURA_LANTERN, BobberCosmetic.forRodId("crimson_rose_rod"));
        assertEquals(BobberCosmetic.HALO_PEARL, BobberCosmetic.forRodId("solterra_sunfire_rod"));
        assertEquals(BobberCosmetic.ROYAL_CROWN, BobberCosmetic.forRodId("dragonic_born_rod"));

        // Verify AutoCatchRodManager.mergeMissingDefaultRods preserves custom existing rod while adding missing V5.3 rods
        java.io.File diskFile = tempDir.resolve("rods.yml").toFile();
        YamlConfiguration existing = new YamlConfiguration();
        existing.set("rods.standard_autocatch.price-rupiah", 99999.0);
        existing.save(diskFile);

        ApexsionsFishing plugin = mock(ApexsionsFishing.class);
        when(plugin.getName()).thenReturn("ApexsionsFishing");
        when(plugin.getDataFolder()).thenReturn(tempDir.toFile());
        when(plugin.getDefaultCatchDelaySeconds()).thenReturn(15);
        when(plugin.getResource("rods.yml")).thenAnswer(inv -> getClass().getClassLoader().getResourceAsStream("rods.yml"));

        AutoCatchRodManager rodMgr = new AutoCatchRodManager(plugin);
        assertEquals(15, rodMgr.getAllRods().size(), "Merged catalog must contain all 15 rods");
        assertEquals(99999.0, rodMgr.getRodData("standard_autocatch").getPriceRupiah(), 1e-6,
                "Existing live server custom price must NOT be overwritten");
        assertNotNull(rodMgr.getRodData("dragonic_born_rod"), "Newly added V5.3 rod must be auto-merged");
    }

    @Test
    @DisplayName("V5.3 FishingBobberService isolates 3D clay_ball ItemDisplay strictly to Java viewers (Bedrock zero-glitch)")
    @SuppressWarnings("unchecked")
    void v53BobberServiceEnforcesBedrockZeroGlitchIsolation() {
        UUID javaUuid = UUID.randomUUID();
        UUID bedrockUuid = new UUID(0L, 123456789L);

        Player javaPlayer = mock(Player.class);
        when(javaPlayer.getUniqueId()).thenReturn(javaUuid);
        when(javaPlayer.getName()).thenReturn("NuevaID");
        when(javaPlayer.isOnline()).thenReturn(true);

        Player bedrockPlayer = mock(Player.class);
        when(bedrockPlayer.getUniqueId()).thenReturn(bedrockUuid);
        when(bedrockPlayer.getName()).thenReturn(".BedrockAngler");
        when(bedrockPlayer.isOnline()).thenReturn(true);

        assertFalse(FishingBobberService.isBedrockViewer(javaPlayer));
        assertTrue(FishingBobberService.isBedrockViewer(bedrockPlayer));

        ApexsionsFishing plugin = mock(ApexsionsFishing.class);
        VaultStorageManager vault = mock(VaultStorageManager.class);
        PlayerFishingStats stats = new PlayerFishingStats(javaUuid);
        when(plugin.isEnabled()).thenReturn(true);
        when(plugin.getVaultStorage()).thenReturn(vault);
        when(vault.getStats(javaUuid)).thenReturn(stats);
        when(plugin.getLogger()).thenReturn(java.util.logging.Logger.getLogger("test"));

        org.bukkit.World world = mock(org.bukkit.World.class);
        org.bukkit.Location loc = new org.bukkit.Location(world, 10.0, 64.0, 10.0);
        org.bukkit.entity.FishHook hook = mock(org.bukkit.entity.FishHook.class);
        when(hook.getWorld()).thenReturn(world);
        when(hook.getLocation()).thenReturn(loc);
        when(hook.isValid()).thenReturn(true);
        when(hook.isDead()).thenReturn(false);

        org.bukkit.entity.ItemDisplay display = mock(org.bukkit.entity.ItemDisplay.class);
        when(display.isValid()).thenReturn(true);
        when(display.isDead()).thenReturn(false);
        when(world.spawn(any(org.bukkit.Location.class), eq(org.bukkit.entity.ItemDisplay.class), any(java.util.function.Consumer.class)))
                .thenReturn(display);

        FishingBobberService.applyBaseBobberDisplaySettings(display, BobberCosmetic.BLACK_HOLE);
        verify(display, times(1)).setVisibleByDefault(false);

        org.bukkit.Server mockServer = mock(org.bukkit.Server.class);
        try (var bukkitMock = org.mockito.Mockito.mockStatic(org.bukkit.Bukkit.class)) {
            bukkitMock.when(org.bukkit.Bukkit::getServer).thenReturn(mockServer);
            bukkitMock.when(org.bukkit.Bukkit::getOnlinePlayers).thenAnswer(inv -> List.of(javaPlayer, bedrockPlayer));

            FishingBobberService svc = new FishingBobberService(plugin);
            svc.attachBobber(javaPlayer, hook, null);

            verify(javaPlayer, times(1)).showEntity(plugin, display);
            verify(bedrockPlayer, never()).showEntity(any(), any());

            svc.revealAllActiveToJavaPlayer(javaPlayer);
            svc.revealAllActiveToJavaPlayer(bedrockPlayer);
            verify(javaPlayer, times(2)).showEntity(plugin, display);
            verify(bedrockPlayer, never()).showEntity(any(), any());
        }
    }
}
