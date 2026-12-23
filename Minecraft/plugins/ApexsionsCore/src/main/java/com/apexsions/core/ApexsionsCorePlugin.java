package com.apexsions.core;

import com.apexsions.core.api.ApexsionsCoreAPI;
import com.apexsions.core.api.ApexsionsCoreAPIImpl;
import com.apexsions.core.api.ApexsionsCoreProvider;
import com.apexsions.core.cache.PlayerCache;
import com.apexsions.core.chat.ChatFormatter;
import com.apexsions.core.chat.ChatListener;
import com.apexsions.core.command.AdminCommand;
import com.apexsions.core.command.KingdomCommand;
import com.apexsions.core.command.LobbyCommand;
import com.apexsions.core.command.RtpCommand;
import com.apexsions.core.config.ConfigManager;
import com.apexsions.core.database.DatabaseManager;
import com.apexsions.core.database.PlayerRepository;
import com.apexsions.core.database.RegionRepository;
import com.apexsions.core.integration.*;
import com.apexsions.core.level.LevelFormula;
import com.apexsions.core.level.LevelManager;
import com.apexsions.core.level.LevelTitleResolver;
import com.apexsions.core.level.reward.RewardManager;
import com.apexsions.core.level.xp.XpService;
import com.apexsions.core.level.xp.XpSourceRegistry;
import com.apexsions.core.player.PlayerDataService;
import com.apexsions.core.player.PlayerListener;
import com.apexsions.core.player.TerritoryListener;
import com.apexsions.core.region.KingdomRtpService;
import com.apexsions.core.region.RegionManager;
import com.apexsions.core.region.RegionTeleportService;
import com.apexsions.core.region.gui.KingdomNavigationGUI;
import com.apexsions.core.region.gui.KingdomProfileGUI;
import com.apexsions.core.region.gui.KingdomTopGUI;
import com.apexsions.core.region.gui.LevelRewardsGUI;
import com.apexsions.core.region.gui.RegionSelectionGUI;
import com.apexsions.core.region.gui.XpGuideGUI;
import com.apexsions.core.war.CombatTagService;
import com.apexsions.core.war.WarManager;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.logging.Level;

/**
 * Main plugin entrypoint for ApexsionsCore on server Apexsions.
 * Designed for Paper 26.2 and Java 21+ with BlueMap and Citizens support.
 */
public class ApexsionsCorePlugin extends JavaPlugin {

    private static ApexsionsCorePlugin instance;

    // Config & Database
    private ConfigManager configManager;
    private DatabaseManager databaseManager;
    private PlayerRepository playerRepository;
    private RegionRepository regionRepository;

    // Cache & Core Services
    private PlayerCache playerCache;
    private PlayerDataService playerDataService;
    private RegionManager regionManager;
    private RegionTeleportService regionTeleportService;
    private KingdomRtpService kingdomRtpService;
    private KingdomNavigationGUI kingdomNavigationGUI;
    private com.apexsions.core.region.gui.ConclaveNavigationGUI conclaveNavigationGUI;
    private RegionSelectionGUI regionSelectionGUI;
    private KingdomProfileGUI kingdomProfileGUI;
    private KingdomTopGUI kingdomTopGUI;
    private LevelRewardsGUI levelRewardsGUI;
    private com.apexsions.core.region.gui.MilestoneRewardPreviewGUI milestoneRewardPreviewGUI;
    private com.apexsions.core.region.gui.StandardLevelRewardPreviewGUI standardLevelRewardPreviewGUI;
    private XpGuideGUI xpGuideGUI;
    private com.apexsions.core.player.MortalEmulationManager mortalEmulationManager;

    // War & Combat
    private CombatTagService combatTagService;
    private WarManager warManager;

    // Warp System
    private com.apexsions.core.warp.WarpManager warpManager;

    // Admin Hub
    private com.apexsions.core.admin.AdminChatInputManager adminChatInputManager;
    private com.apexsions.core.admin.AdminHubManager adminHubManager;

    // Progression & Rewards
    private LevelFormula levelFormula;
    private LevelTitleResolver levelTitleResolver;
    private LevelManager levelManager;
    private RewardManager rewardManager;
    private XpSourceRegistry xpSourceRegistry;
    private XpService xpService;

    // Chat System
    private ChatFormatter chatFormatter;

    // Integrations
    private LuckPermsHook luckPermsHook;
    private VaultHook vaultHook;
    private PlaceholderApiHook placeholderApiHook;
    private EssentialsHook essentialsHook;
    private BlueMapHook blueMapHook;
    private CitizensHook citizensHook;
    private TerritoryListener territoryListener;

    // Rank, Titles, VFX, Legendary Weapons & 3D Cosmetics
    private com.apexsions.core.rank.RankAnimationManager rankAnimationManager;
    private com.apexsions.core.title.TitleManager titleManager;
    private com.apexsions.core.vfx.VfxDisplayManager vfxDisplayManager;
    private com.apexsions.core.cosmetics.CosmeticDisplayManager cosmeticDisplayManager;
    private com.apexsions.core.cosmetics.CosmeticsManager cosmeticsManager;
    private com.apexsions.core.cosmetics.CosmeticAbilityManager cosmeticAbilityManager;
    private com.apexsions.core.weapons.LegendaryWeaponManager legendaryWeaponManager;
    private com.apexsions.core.weapons.MythicLibSkillVfxBridge mythicLibSkillVfxBridge;
    private com.apexsions.core.motd.MotdManager motdManager;
    private com.apexsions.core.maintenance.MaintenanceManager maintenanceManager;

    // Kits & Armor Set Bonus Engine
    private com.apexsions.core.kit.KitManager kitManager;
    private com.apexsions.core.kit.KitArmorSetListener kitArmorSetListener;

    // Kingdom Traits & Buffs Engine
    private com.apexsions.core.kingdom.KingdomBuffManager kingdomBuffManager;
    private com.apexsions.core.kingdom.KingdomBuffListener kingdomBuffListener;

    // Public API & Web Bridge
    private ApexsionsCoreAPI api;
    private com.apexsions.core.integration.web.WebBridgeService webBridgeService;

    // Sions Temporal Reconstruction Engine
    private com.apexsions.core.sions.SionsTemporalService sionsTemporalService;

    // Vanish Subsystem
    private com.apexsions.core.vanish.VanishManager vanishManager;

    // Player Level Attribute Progression & Combat Engine
    private com.apexsions.core.level.stat.PlayerAttributeService playerAttributeService;

    // Land Claim & Territory Protection Subsystem
    private com.apexsions.core.claim.ClaimRepository claimRepository;
    private com.apexsions.core.claim.ClaimManager claimManager;
    private com.apexsions.core.claim.gui.ClaimGUI claimGUI;
    private com.apexsions.core.claim.ClaimProtectionListener claimProtectionListener;

    // Security & Anti-Abuse Subsystem
    private com.apexsions.core.security.AntiXrayListener antiXrayListener;
    private com.apexsions.core.security.RedstoneWatchdogListener redstoneWatchdogListener;
    private com.apexsions.core.security.MovementSecurityListener movementSecurityListener;
    private com.apexsions.core.security.AuthSecurityGateKeeper authSecurityGateKeeper;
    private com.apexsions.core.security.CombatSecurityListener combatSecurityListener;
    private com.apexsions.core.security.PacketExploitListener packetExploitListener;
    private com.apexsions.core.security.PluginSecurityListener pluginSecurityListener;

    // Unified Moderation & Ban Subsystem
    private com.apexsions.core.moderation.BanRepository banRepository;
    private com.apexsions.core.moderation.BanManager banManager;

    // Death Coordinates Subsystem
    private com.apexsions.core.player.DeathCoordinateManager deathCoordinateManager;

    // Player Grave / Tombstone Subsystem
    private com.apexsions.core.grave.GraveRepository graveRepository;
    private com.apexsions.core.grave.GraveManager graveManager;

    // Player Bounty Subsystem
    private com.apexsions.core.bounty.BountyRepository bountyRepository;
    private com.apexsions.core.bounty.BountyManager bountyManager;

    // Smart Mob Stacking Engine
    private com.apexsions.core.stack.MobStackManager mobStackManager;

    // Two-line overhead player nameplate (TextDisplay)
    private com.apexsions.core.nameplate.NameplateManager nameplateManager;

    // Resource pack load status tracker (per-viewer PUA glyph vs MiniMessage fallback)
    private com.apexsions.core.resourcepack.ResourcePackTracker resourcePackTracker;

    // Dropped Item Stacking & Hologram Engine
    private com.apexsions.core.stack.ItemStackManager itemStackManager;

    // Container Sort & Quick Deposit
    private com.apexsions.core.container.ContainerSortManager containerSortManager;

    // Shared Economy Bridge & Wandering Black Market Caravan
    private com.apexsions.core.integration.EconomyBridge economyBridge;
    private com.apexsions.core.caravan.CaravanManager caravanManager;

    // Pose & Emotes Subsystem
    private com.apexsions.core.pose.PoseManager poseManager;

    // Single-Player Sleep Subsystem
    private com.apexsions.core.sleep.SleepManager sleepManager;

    // Vote Party & Daily Login Streak Subsystems
    private com.apexsions.core.vote.VotePartyManager votePartyManager;

    // V5.5 Custom HUD Compass, Preferences & Ribbon Banners
    private com.apexsions.core.ui.HudPreferenceStore hudPreferenceStore;
    private com.apexsions.core.ui.ApexsionsHudManager hudManager;
    // V5.6 Native Java RPG UX Engines & 7-Zone ScreenChoreographer
    private com.apexsions.core.ui.TooltipStyleManager tooltipStyleManager;
    private com.apexsions.core.ui.ActionBarArbiter actionBarArbiter;
    private com.apexsions.core.ui.ApexsionsAudioManager audioManager;
    private com.apexsions.core.ui.NativeToastManager nativeToastManager;
    private com.apexsions.core.ui.NativeDialogManager nativeDialogManager;
    private com.apexsions.core.kiosk.WorldKioskManager worldKioskManager;
    private com.apexsions.core.ui.FloatingCombatTextManager floatingCombatTextManager;
    private com.apexsions.core.ui.CombatHudService combatHudService;
    private com.apexsions.core.ui.ServerLinksManager serverLinksManager;
    private com.apexsions.core.ui.ScreenChoreographer screenChoreographer;
    private com.apexsions.core.daily.DailyRewardManager dailyRewardManager;

    // Seasonal Dimension Phase Gate & First-Minute Onboarding Hub
    private com.apexsions.core.phase.PhaseGateManager phaseGateManager;
    private com.apexsions.core.onboarding.OnboardingManager onboardingManager;
    private com.apexsions.core.onboarding.OnboardingHubGUI onboardingHubGUI;

    @Override
    public void onLoad() {
        applyDisableChannelLimit();
    }

    @Override
    public void onEnable() {
        instance = this;
        applyDisableChannelLimit();
        long startTime = System.currentTimeMillis();

        getLogger().info("=========================================");
        getLogger().info("Starting ApexsionsCore v" + getPluginMeta().getVersion() + " (Apexsions / Paper 26.2)...");
        getLogger().info("=========================================");

        try {
            // 1. Configuration (Modular YAMLs)
            this.configManager = new ConfigManager(this);
            this.configManager.load();

            // 2. Database & Repositories
            this.databaseManager = new DatabaseManager(this, configManager);
            this.databaseManager.initialize();
            this.playerRepository = new PlayerRepository(this, databaseManager);
            this.regionRepository = new RegionRepository(this, databaseManager);

            // 3. Caches & Player Services
            try {
                com.github.benmanes.caffeine.cache.RemovalCause.values();
                com.github.benmanes.caffeine.cache.Cache<String, String> warmup = com.github.benmanes.caffeine.cache.Caffeine.newBuilder()
                        .maximumSize(10)
                        .expireAfterWrite(1, java.util.concurrent.TimeUnit.MINUTES)
                        .build();
                warmup.put("warmup", "1");
                warmup.put("warmup", "2"); // forces BoundedLocalCache$UpdateTask
                warmup.invalidate("warmup"); // forces BoundedLocalCache$RemovalTask
                warmup.cleanUp(); // forces BoundedLocalCache$PerformCleanupTask
            } catch (Throwable t) {
                getLogger().warning("Failed to preload Caffeine classes: " + t.getMessage());
            }
            this.playerCache = new PlayerCache();
            this.playerDataService = new PlayerDataService(this, playerRepository, playerCache);

            // 4. Regions & GUIs
            this.regionManager = new RegionManager(this, regionRepository);
            this.regionManager.loadRegions();
            this.regionTeleportService = new RegionTeleportService(this);
            this.kingdomRtpService = new KingdomRtpService(this);

            this.kingdomNavigationGUI = new KingdomNavigationGUI(this);
            Bukkit.getPluginManager().registerEvents(kingdomNavigationGUI, this);

            this.conclaveNavigationGUI = new com.apexsions.core.region.gui.ConclaveNavigationGUI(this);
            Bukkit.getPluginManager().registerEvents(conclaveNavigationGUI, this);

            this.mortalEmulationManager = new com.apexsions.core.player.MortalEmulationManager(this);

            this.regionSelectionGUI = new RegionSelectionGUI(this);
            Bukkit.getPluginManager().registerEvents(regionSelectionGUI, this);

            this.kingdomProfileGUI = new KingdomProfileGUI(this);
            Bukkit.getPluginManager().registerEvents(kingdomProfileGUI, this);

            this.kingdomTopGUI = new KingdomTopGUI(this);
            Bukkit.getPluginManager().registerEvents(kingdomTopGUI, this);

            Bukkit.getPluginManager().registerEvents(new com.apexsions.core.region.gui.KingdomInfoGUI(this), this);
            Bukkit.getPluginManager().registerEvents(new com.apexsions.core.region.gui.KingdomConfirmGUI(this), this);

            this.levelRewardsGUI = new LevelRewardsGUI(this);
            Bukkit.getPluginManager().registerEvents(levelRewardsGUI, this);

            this.milestoneRewardPreviewGUI = new com.apexsions.core.region.gui.MilestoneRewardPreviewGUI(this);
            Bukkit.getPluginManager().registerEvents(milestoneRewardPreviewGUI, this);

            this.standardLevelRewardPreviewGUI = new com.apexsions.core.region.gui.StandardLevelRewardPreviewGUI(this);
            Bukkit.getPluginManager().registerEvents(standardLevelRewardPreviewGUI, this);

            this.xpGuideGUI = new XpGuideGUI(this);
            Bukkit.getPluginManager().registerEvents(xpGuideGUI, this);

            this.combatTagService = new CombatTagService(this);
            this.warManager = new WarManager(this);

            // 5. Warp System & Admin Hub
            this.warpManager = new com.apexsions.core.warp.WarpManager(this);
            Bukkit.getPluginManager().registerEvents(new com.apexsions.core.gui.warp.WarpGUIListener(), this);
            Bukkit.getPluginManager().registerEvents(new com.apexsions.core.war.KingdomProtectionListener(this), this);

            this.adminChatInputManager = new com.apexsions.core.admin.AdminChatInputManager(this);
            this.adminHubManager = new com.apexsions.core.admin.AdminHubManager(this);
            Bukkit.getPluginManager().registerEvents(new com.apexsions.core.gui.admin.AdminHubListener(), this);

            // 6. Progression (Level, XP, Rewards)
            this.levelFormula = new LevelFormula(configManager);
            this.levelTitleResolver = new LevelTitleResolver(this);
            this.levelManager = new LevelManager(this, levelFormula, levelTitleResolver);
            this.rewardManager = new RewardManager(this);
            this.rewardManager.loadRewards();

            this.xpService = new XpService(this);
            this.xpSourceRegistry = new XpSourceRegistry(this);
            this.xpSourceRegistry.registerAll();

            // Player Level Attribute Progression & Combat Engine
            this.playerAttributeService = new com.apexsions.core.level.stat.PlayerAttributeService(this);
            Bukkit.getPluginManager().registerEvents(playerAttributeService, this);
            Bukkit.getPluginManager().registerEvents(new com.apexsions.core.combat.PlayerCombatProgressionListener(this), this);

            // 7. Rank Animation, Titles, 4-Layer Pixel VFX, Legendary Weapons & 3D Cosmetics Engine
            this.rankAnimationManager = new com.apexsions.core.rank.RankAnimationManager(this);
            this.rankAnimationManager.start();

            this.titleManager = new com.apexsions.core.title.TitleManager(this);

            this.vfxDisplayManager = new com.apexsions.core.vfx.VfxDisplayManager(this);
            this.vfxDisplayManager.start();

            this.cosmeticDisplayManager = new com.apexsions.core.cosmetics.CosmeticDisplayManager(this);
            Bukkit.getPluginManager().registerEvents(this.cosmeticDisplayManager, this);

            this.cosmeticsManager = new com.apexsions.core.cosmetics.CosmeticsManager(this);
            this.cosmeticsManager.start();
            Bukkit.getPluginManager().registerEvents(this.cosmeticsManager, this);
            Bukkit.getPluginManager().registerEvents(new com.apexsions.core.cosmetics.gui.CosmeticsGUIListener(), this);

            this.legendaryWeaponManager = new com.apexsions.core.weapons.LegendaryWeaponManager(this, this.vfxDisplayManager);
            this.legendaryWeaponManager.start();
            Bukkit.getPluginManager().registerEvents(this.legendaryWeaponManager, this);

            this.mythicLibSkillVfxBridge = new com.apexsions.core.weapons.MythicLibSkillVfxBridge(this, this.legendaryWeaponManager);
            this.mythicLibSkillVfxBridge.register();

            this.cosmeticAbilityManager = new com.apexsions.core.cosmetics.CosmeticAbilityManager(this);
            Bukkit.getPluginManager().registerEvents(this.cosmeticAbilityManager, this);

            // Death Coordinates Subsystem
            this.deathCoordinateManager = new com.apexsions.core.player.DeathCoordinateManager(this);

            // Player Grave / Tombstone Subsystem
            this.graveRepository = new com.apexsions.core.grave.GraveRepository(databaseManager, getLogger());
            this.graveManager = new com.apexsions.core.grave.GraveManager(this, graveRepository);
            this.graveManager.start();
            Bukkit.getPluginManager().registerEvents(new com.apexsions.core.grave.GraveListener(this, graveManager), this);

            // Player Bounty Subsystem
            this.bountyRepository = new com.apexsions.core.bounty.BountyRepository(databaseManager, getLogger());
            this.bountyManager = new com.apexsions.core.bounty.BountyManager(this, bountyRepository);
            this.bountyManager.start();
            Bukkit.getPluginManager().registerEvents(new com.apexsions.core.bounty.BountyListener(bountyManager), this);

            // Smart Mob Stacking Engine (TPS stability + Bedrock FPS)
            this.mobStackManager = new com.apexsions.core.stack.MobStackManager(this);
            this.mobStackManager.start();
            Bukkit.getPluginManager().registerEvents(new com.apexsions.core.stack.MobStackListener(mobStackManager), this);

            // Resource pack status tracker (Java pixel-art glyphs vs Bedrock/fallback pills)
            this.resourcePackTracker = new com.apexsions.core.resourcepack.ResourcePackTracker();
            Bukkit.getPluginManager().registerEvents(this.resourcePackTracker, this);
            this.resourcePackTracker.recheckOnlinePlayers();

            // Two-line overhead player nameplate (floating TextDisplay; never a passenger)
            this.nameplateManager = new com.apexsions.core.nameplate.NameplateManager(this);
            this.nameplateManager.start();
            Bukkit.getPluginManager().registerEvents(nameplateManager, this);

            // Dropped Item Stacking & Hologram Engine (TPS stability + uncapped 64+ stacking)
            this.itemStackManager = new com.apexsions.core.stack.ItemStackManager(this);
            this.itemStackManager.start();
            Bukkit.getPluginManager().registerEvents(new com.apexsions.core.stack.ItemStackListener(itemStackManager), this);

            // Container Sort & Quick Deposit (/sort, /deposit, sneak-punch)
            this.containerSortManager = new com.apexsions.core.container.ContainerSortManager(this);
            Bukkit.getPluginManager().registerEvents(new com.apexsions.core.container.ContainerListener(containerSortManager), this);

            // Wandering Black Market Caravan (weekend money sink)
            this.economyBridge = new com.apexsions.core.integration.EconomyBridge(this);
            this.caravanManager = new com.apexsions.core.caravan.CaravanManager(this, economyBridge);
            this.caravanManager.start();
            Bukkit.getPluginManager().registerEvents(new com.apexsions.core.caravan.CaravanListener(caravanManager), this);

            // Pose & Emotes Subsystem (/sit, /lay, /crawl, /spin, chairs)
            this.poseManager = new com.apexsions.core.pose.PoseManager(this);
            Bukkit.getPluginManager().registerEvents(new com.apexsions.core.pose.PoseListener(this, this.poseManager), this);

            // 8. Listeners
            Bukkit.getPluginManager().registerEvents(new PlayerListener(this), this);
            Bukkit.getPluginManager().registerEvents(new com.apexsions.core.anvil.AnvilListener(this), this);
            this.territoryListener = new TerritoryListener(this);
            Bukkit.getPluginManager().registerEvents(territoryListener, this);

            // Kits & Armor Set Bonus Engine
            this.kitManager = new com.apexsions.core.kit.KitManager(this);
            this.kitArmorSetListener = new com.apexsions.core.kit.KitArmorSetListener(this);
            Bukkit.getPluginManager().registerEvents(kitArmorSetListener, this);
            Bukkit.getPluginManager().registerEvents(new com.apexsions.core.kit.KitGUIListener(), this);

            // Server MOTD & Ping Manager
            this.motdManager = new com.apexsions.core.motd.MotdManager(this);
            Bukkit.getPluginManager().registerEvents(this.motdManager, this);

            // Server Maintenance Mode Subsystem
            this.maintenanceManager = new com.apexsions.core.maintenance.MaintenanceManager(this);
            Bukkit.getPluginManager().registerEvents(this.maintenanceManager, this);

            // 9. Chat System (Only register fallback if ApexsionsChat is not installed)
            if (this.configManager.isChatEnabled() && !Bukkit.getPluginManager().isPluginEnabled("ApexsionsChat")) {
                this.chatFormatter = new ChatFormatter(this);
                Bukkit.getPluginManager().registerEvents(new ChatListener(this, chatFormatter), this);
            }

            // 8. Integrations
            this.luckPermsHook = new LuckPermsHook(this);
            this.luckPermsHook.initialize();

            this.vaultHook = new VaultHook(this);
            this.vaultHook.initialize();

            if (Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
                this.placeholderApiHook = new PlaceholderApiHook(this, "apexsions");
                this.placeholderApiHook.register();
                new PlaceholderApiHook(this, "apexsionscore").register();
                getLogger().info("PlaceholderAPI expansions (%apexsions_*% and %apexsionscore_*%) registered successfully.");
            }

            this.essentialsHook = new EssentialsHook(this);
            this.essentialsHook.initialize();
            Bukkit.getPluginManager().registerEvents(new TpaRestrictionListener(this), this);

            this.blueMapHook = new BlueMapHook(this);
            this.blueMapHook.initialize();

            this.citizensHook = new CitizensHook(this);
            this.citizensHook.initialize();

            // 9. Sions Temporal Reconstruction Engine
            this.sionsTemporalService = new com.apexsions.core.sions.SionsTemporalService(this);
            this.sionsTemporalService.start();
            Bukkit.getPluginManager().registerEvents(new com.apexsions.core.sions.SionsTemporalListener(sionsTemporalService), this);
            Bukkit.getPluginManager().registerEvents(new com.apexsions.core.sions.SionsContainerLockListener(sionsTemporalService), this);

            // Vanish Subsystem
            this.vanishManager = new com.apexsions.core.vanish.VanishManager(this);
            Bukkit.getPluginManager().registerEvents(new com.apexsions.core.vanish.VanishListener(this, vanishManager), this);

            // 11. Kingdom Buffs & Traits Engine
            this.kingdomBuffManager = new com.apexsions.core.kingdom.KingdomBuffManager(this);
            this.kingdomBuffManager.start();
            this.kingdomBuffListener = new com.apexsions.core.kingdom.KingdomBuffListener(this, kingdomBuffManager);
            Bukkit.getPluginManager().registerEvents(kingdomBuffListener, this);
            Bukkit.getPluginManager().registerEvents(new com.apexsions.core.kingdom.FarmingIrrigationListener(this), this);

            // 12. Public API
            this.api = new ApexsionsCoreAPIImpl(this);
            ApexsionsCoreProvider.register(this.api);

            // 13. Web Platform Status Bridge
            this.webBridgeService = new com.apexsions.core.integration.web.WebBridgeService(this);
            this.webBridgeService.start();
            registerBattlePassEventListener();

            // 14. Inbound Vote Integration (NuVotifier / Votifier) + Vote Party & Daily Login Streak
            this.votePartyManager = new com.apexsions.core.vote.VotePartyManager(this);
            new com.apexsions.core.listener.VoteListener(this).registerIfAvailable();
            this.dailyRewardManager = new com.apexsions.core.daily.DailyRewardManager(this);
            Bukkit.getPluginManager().registerEvents(new com.apexsions.core.daily.DailyRewardGUI.GuiListener(), this);
            Bukkit.getPluginManager().registerEvents(new com.apexsions.core.daily.DailyRewardListener(this, dailyRewardManager), this);

            // 15. Sovereign Land Claim & Territory Anti-Grief Engine
            this.claimRepository = new com.apexsions.core.claim.ClaimRepository(databaseManager, getLogger());
            this.claimManager = new com.apexsions.core.claim.ClaimManager(this, claimRepository);
            this.claimManager.loadClaims();
            this.claimGUI = new com.apexsions.core.claim.gui.ClaimGUI(this, claimManager);
            Bukkit.getPluginManager().registerEvents(claimGUI, this);
            this.claimProtectionListener = new com.apexsions.core.claim.ClaimProtectionListener(this, claimManager);
            Bukkit.getPluginManager().registerEvents(claimProtectionListener, this);

            // 16. Security Subsystems (Anti-XRay, Redstone Watchdog, Movement/Fly Hack, Auth Gatekeeper, Combat, Packet Exploits)
            this.antiXrayListener = new com.apexsions.core.security.AntiXrayListener(this);
            Bukkit.getPluginManager().registerEvents(antiXrayListener, this);
            this.redstoneWatchdogListener = new com.apexsions.core.security.RedstoneWatchdogListener(this);
            Bukkit.getPluginManager().registerEvents(redstoneWatchdogListener, this);
            this.movementSecurityListener = new com.apexsions.core.security.MovementSecurityListener(this);
            Bukkit.getPluginManager().registerEvents(movementSecurityListener, this);
            this.authSecurityGateKeeper = new com.apexsions.core.security.AuthSecurityGateKeeper(this);
            Bukkit.getPluginManager().registerEvents(authSecurityGateKeeper, this);
            Bukkit.getPluginManager().registerEvents(new com.apexsions.core.security.BedrockIdentityGuardListener(this), this);
            this.combatSecurityListener = new com.apexsions.core.security.CombatSecurityListener(this);
            Bukkit.getPluginManager().registerEvents(combatSecurityListener, this);
            this.packetExploitListener = new com.apexsions.core.security.PacketExploitListener(this);
            Bukkit.getPluginManager().registerEvents(packetExploitListener, this);
            this.pluginSecurityListener = new com.apexsions.core.security.PluginSecurityListener(this);
            Bukkit.getPluginManager().registerEvents(pluginSecurityListener, this);

            // 17. Unified Moderation & Ban Engine (Inter-plugin centralized ban/unban)
            this.banRepository = new com.apexsions.core.moderation.BanRepository(this, databaseManager);
            this.banManager = new com.apexsions.core.moderation.BanManager(this, banRepository);
            Bukkit.getPluginManager().registerEvents(new com.apexsions.core.moderation.BanGateListener(this, banManager), this);

            // 18. Single-Player Sleep Subsystem
            this.sleepManager = new com.apexsions.core.sleep.SleepManager(this);
            this.sleepManager.initialize();
            Bukkit.getPluginManager().registerEvents(new com.apexsions.core.sleep.SleepListener(this, sleepManager), this);

            // 18b. Seasonal Dimension Phase Gate (Nether/End Locks) & Onboarding Hub + Just-in-Time Tips
            this.phaseGateManager = new com.apexsions.core.phase.PhaseGateManager(this);
            Bukkit.getPluginManager().registerEvents(new com.apexsions.core.phase.PhaseGateListener(phaseGateManager), this);
            this.onboardingManager = new com.apexsions.core.onboarding.OnboardingManager(this);
            this.onboardingHubGUI = new com.apexsions.core.onboarding.OnboardingHubGUI(this);
            Bukkit.getPluginManager().registerEvents(onboardingHubGUI, this);
            Bukkit.getPluginManager().registerEvents(new com.apexsions.core.onboarding.OnboardingListener(this, onboardingManager, onboardingHubGUI), this);

            // 18c. V5.5 + V5.6 Custom HUD, ScreenChoreographer & Native Java RPG UX Engines
            this.hudPreferenceStore = new com.apexsions.core.ui.HudPreferenceStore(this);
            this.tooltipStyleManager = new com.apexsions.core.ui.TooltipStyleManager();
            this.actionBarArbiter = new com.apexsions.core.ui.ActionBarArbiter();
            this.audioManager = new com.apexsions.core.ui.ApexsionsAudioManager(this, hudPreferenceStore);
            this.nativeToastManager = new com.apexsions.core.ui.NativeToastManager(this, hudPreferenceStore, audioManager);
            this.nativeDialogManager = new com.apexsions.core.ui.NativeDialogManager(this, hudPreferenceStore, audioManager);
            this.floatingCombatTextManager = new com.apexsions.core.ui.FloatingCombatTextManager(this, hudPreferenceStore);
            this.combatHudService = new com.apexsions.core.ui.CombatHudService(this, hudPreferenceStore, actionBarArbiter);
            this.serverLinksManager = new com.apexsions.core.ui.ServerLinksManager(this);
            this.serverLinksManager.setDialogManager(nativeDialogManager);
            this.hudManager = new com.apexsions.core.ui.ApexsionsHudManager(this, hudPreferenceStore);
            this.screenChoreographer = new com.apexsions.core.ui.ScreenChoreographer(
                    this, hudManager, nativeToastManager, actionBarArbiter, audioManager
            );
            this.hudManager.setChoreographer(screenChoreographer);
            this.hudManager.setAudioManager(audioManager);
            this.nativeToastManager.setChoreographer(screenChoreographer);

            this.hudManager.start();
            this.audioManager.start();
            this.nativeToastManager.start();
            this.nativeDialogManager.start();
            this.worldKioskManager = new com.apexsions.core.kiosk.WorldKioskManager(this);
            this.worldKioskManager.start();

            Bukkit.getPluginManager().registerEvents(hudManager, this);
            Bukkit.getPluginManager().registerEvents(tooltipStyleManager, this);
            Bukkit.getPluginManager().registerEvents(actionBarArbiter, this);
            Bukkit.getPluginManager().registerEvents(audioManager, this);
            Bukkit.getPluginManager().registerEvents(nativeToastManager, this);
            Bukkit.getPluginManager().registerEvents(floatingCombatTextManager, this);
            Bukkit.getPluginManager().registerEvents(combatHudService, this);
            Bukkit.getPluginManager().registerEvents(serverLinksManager, this);
            Bukkit.getPluginManager().registerEvents(worldKioskManager, this);
            Bukkit.getPluginManager().registerEvents(new com.apexsions.core.ui.HudToggleGUI.GuiListener(), this);

            // 19. Command Registration (All subsystems and managers are fully active)
            registerCommands();

            // Neutralize and override conflicting Essentials moderation commands
            com.apexsions.core.moderation.EssentialsBanOverride.overrideEssentials(this);

            // Initial Land Claims Web Sync
            if (this.webBridgeService != null) {
                Bukkit.getScheduler().runTaskLater(this, () -> {
                    this.webBridgeService.syncClaimsAsync(this.claimManager.getAllClaims());
                }, 100L);
            }

            long elapsed = System.currentTimeMillis() - startTime;
            getLogger().info("ApexsionsCore loaded and enabled successfully in " + elapsed + "ms!");
        } catch (Exception e) {
            getLogger().log(Level.SEVERE, "Critical failure during ApexsionsCore startup!", e);
            getServer().getPluginManager().disablePlugin(this);
        }
    }

    @Override
    public void onDisable() {
        getLogger().info("Disabling ApexsionsCore...");

        // Stop Sions Temporal Service
        if (sionsTemporalService != null) {
            safeShutdown("sionsTemporalService", sionsTemporalService::onDisable);
        }

        if (vanishManager != null) {
            safeShutdown("vanishManager", vanishManager::shutdown);
        }

        // Stop Web Bridge Service
        if (webBridgeService != null) {
            safeShutdown("webBridgeService", webBridgeService::stop);
        }

        // Unregister Public API
        safeShutdown("ApexsionsCoreProvider", ApexsionsCoreProvider::unregister);

        // Stop Cosmetics and Rank Animation
        if (rankAnimationManager != null) {
            safeShutdown("rankAnimationManager", rankAnimationManager::stop);
        }
        if (cosmeticAbilityManager != null) {
            safeShutdown("cosmeticAbilityManager", cosmeticAbilityManager::stop);
        }
        if (legendaryWeaponManager != null) {
            safeShutdown("legendaryWeaponManager", legendaryWeaponManager::stop);
        }
        if (cosmeticsManager != null) {
            safeShutdown("cosmeticsManager", cosmeticsManager::stop);
        }
        if (cosmeticDisplayManager != null) {
            safeShutdown("cosmeticDisplayManager", cosmeticDisplayManager::stop);
        }
        if (vfxDisplayManager != null) {
            safeShutdown("vfxDisplayManager", vfxDisplayManager::stop);
        }
        if (kingdomBuffManager != null) {
            safeShutdown("kingdomBuffManager", kingdomBuffManager::stop);
        }
        if (kitManager != null) {
            safeShutdown("kitManager", kitManager::saveCooldownsSync);
        }
        if (votePartyManager != null) {
            safeShutdown("votePartyManager", votePartyManager::saveSync);
        }
        if (dailyRewardManager != null) {
            safeShutdown("dailyRewardManager", dailyRewardManager::saveSync);
        }
        if (onboardingManager != null) {
            safeShutdown("onboardingManager", onboardingManager::saveSync);
        }
        if (floatingCombatTextManager != null) {
            safeShutdown("floatingCombatTextManager", floatingCombatTextManager::shutdownSync);
        }
        if (nativeToastManager != null) {
            safeShutdown("nativeToastManager", nativeToastManager::stop);
        }
        if (nativeDialogManager != null) {
            safeShutdown("nativeDialogManager", nativeDialogManager::stop);
        }
        if (worldKioskManager != null) {
            safeShutdown("worldKioskManager", worldKioskManager::shutdownSync);
        }
        if (audioManager != null) {
            safeShutdown("audioManager", audioManager::stop);
        }
        if (hudManager != null) {
            safeShutdown("hudManager", hudManager::stop);
        } else if (hudPreferenceStore != null) {
            safeShutdown("hudPreferenceStore", hudPreferenceStore::saveSync);
        }

        // Cleanup active seats & reset poses
        if (poseManager != null) {
            safeShutdown("poseManager", poseManager::cleanupAll);
        }

        // Flush all cached player profiles safely to database
        if (playerDataService != null) {
            safeShutdown("playerDataService", playerDataService::flushAll);
        }

        // Persist active graves so no stored items are lost across restarts
        if (graveManager != null) {
            safeShutdown("graveManager", graveManager::shutdown);
        }

        // Stop mob stacking sweep
        if (mobStackManager != null) {
            safeShutdown("mobStackManager", mobStackManager::stop);
        }

        // Remove overhead nameplates
        if (nameplateManager != null) {
            safeShutdown("nameplateManager", nameplateManager::stop);
        }

        // Stop item stacking sweep
        if (itemStackManager != null) {
            safeShutdown("itemStackManager", itemStackManager::stop);
        }

        // Remove transient caravan NPC
        if (caravanManager != null) {
            safeShutdown("caravanManager", caravanManager::stop);
        }

        // Shutdown database connection pool
        if (databaseManager != null) {
            safeShutdown("databaseManager", databaseManager::shutdown);
        }

        instance = null;
        getLogger().info("ApexsionsCore has been safely disabled.");
    }

    private void safeShutdown(String component, Runnable action) {
        try {
            action.run();
        } catch (Throwable t) {
            getLogger().log(Level.WARNING, "Error while shutting down " + component + ": " + t.getMessage(), t);
        }
    }

    private void registerCommands() {
        // /link
        com.apexsions.core.command.LinkCommand linkHandler = new com.apexsions.core.command.LinkCommand(this);
        PluginCommand linkCmd = getCommand("link");
        if (linkCmd != null) {
            linkCmd.setExecutor(linkHandler);
            linkCmd.setTabCompleter(linkHandler);
        }

        // /sync (aliases: /websync)
        com.apexsions.core.command.SyncCommand syncHandler = new com.apexsions.core.command.SyncCommand(this);
        PluginCommand syncCmd = getCommand("sync");
        if (syncCmd != null) {
            syncCmd.setExecutor(syncHandler);
            syncCmd.setTabCompleter(syncHandler);
        }

        // /lobby
        PluginCommand lobbyCmd = getCommand("lobby");
        if (lobbyCmd != null) {
            lobbyCmd.setExecutor(new LobbyCommand(this));
        }

        // /region (aliases: /kingdom, /k, /kingdoms)
        KingdomCommand regionHandler = new KingdomCommand(this);
        PluginCommand regionCmd = getCommand("region");
        if (regionCmd != null) {
            regionCmd.setExecutor(regionHandler);
            regionCmd.setTabCompleter(regionHandler);
        }
        PluginCommand kingdomCmd = getCommand("kingdom");
        if (kingdomCmd != null) {
            kingdomCmd.setExecutor(regionHandler);
            kingdomCmd.setTabCompleter(regionHandler);
        }

        // /apexsionscore (aliases: /ac, /kingdomcore, /kc)
        AdminCommand adminHandler = new AdminCommand(this);
        PluginCommand adminCmd = getCommand("apexsionscore");
        if (adminCmd != null) {
            adminCmd.setExecutor(adminHandler);
            adminCmd.setTabCompleter(adminHandler);
        }
        PluginCommand legacyAdminCmd = getCommand("kingdomcore");
        if (legacyAdminCmd != null) {
            legacyAdminCmd.setExecutor(adminHandler);
            legacyAdminCmd.setTabCompleter(adminHandler);
        }

        // /level (aliases: /lvl, /profile, /rewards, /exp, /xpguide)
        PluginCommand levelCmd = getCommand("level");
        if (levelCmd != null) {
            levelCmd.setExecutor(regionHandler);
            levelCmd.setTabCompleter(regionHandler);
        }

        // /rtp (aliases: /wild, /wilderness, /krtp, /randomteleport, /rtpkingdom)
        com.apexsions.core.command.RtpCommand rtpHandler = new com.apexsions.core.command.RtpCommand(this);
        PluginCommand rtpCmd = getCommand("rtp");
        if (rtpCmd != null) {
            rtpCmd.setExecutor(rtpHandler);
            rtpCmd.setTabCompleter(rtpHandler);
        }
        PluginCommand wildCmd = getCommand("wild");
        if (wildCmd != null) {
            wildCmd.setExecutor(rtpHandler);
            wildCmd.setTabCompleter(rtpHandler);
        }
        PluginCommand tprCmd = getCommand("tpr");
        if (tprCmd != null) {
            tprCmd.setExecutor(rtpHandler);
            tprCmd.setTabCompleter(rtpHandler);
        }

        // /warp (aliases: /warps, /warpmgr, /warpadmin)
        com.apexsions.core.command.WarpCommand warpHandler = new com.apexsions.core.command.WarpCommand(this);
        PluginCommand warpCmd = getCommand("warp");
        if (warpCmd != null) {
            warpCmd.setExecutor(warpHandler);
            warpCmd.setTabCompleter(warpHandler);
        }
        PluginCommand warpsCmd = getCommand("warps");
        if (warpsCmd != null) {
            warpsCmd.setExecutor(warpHandler);
            warpsCmd.setTabCompleter(warpHandler);
        }
        PluginCommand warpMgrCmd = getCommand("warpmgr");
        if (warpMgrCmd != null) {
            warpMgrCmd.setExecutor(warpHandler);
            warpMgrCmd.setTabCompleter(warpHandler);
        }

        // /admingui (aliases: /apexadmin, /aadmin, /aa)
        com.apexsions.core.command.AdminHubCommand hubHandler = new com.apexsions.core.command.AdminHubCommand(this);
        PluginCommand adminGuiCmd = getCommand("admingui");
        if (adminGuiCmd != null) {
            adminGuiCmd.setExecutor(hubHandler);
            adminGuiCmd.setTabCompleter(hubHandler);
        }
        PluginCommand apexAdminCmd = getCommand("apexadmin");
        if (apexAdminCmd != null) {
            apexAdminCmd.setExecutor(hubHandler);
            apexAdminCmd.setTabCompleter(hubHandler);
        }
        PluginCommand aAdminCmd = getCommand("aadmin");
        if (aAdminCmd != null) {
            aAdminCmd.setExecutor(hubHandler);
            aAdminCmd.setTabCompleter(hubHandler);
        }

        // /titles (aliases: /tags, /title, /tag)
        com.apexsions.core.command.TitlesCommand titlesHandler = new com.apexsions.core.command.TitlesCommand(this);
        PluginCommand titlesCmd = getCommand("titles");
        if (titlesCmd != null) {
            titlesCmd.setExecutor(titlesHandler);
            titlesCmd.setTabCompleter(titlesHandler);
        }

        // /cosmetics (aliases: /cosmetic, /wings, /sayap, /aura, /auras, /trail, /trails)
        com.apexsions.core.command.CosmeticsCommand cosmeticsHandler = new com.apexsions.core.command.CosmeticsCommand(this);
        PluginCommand cosmeticsCmd = getCommand("cosmetics");
        if (cosmeticsCmd != null) {
            cosmeticsCmd.setExecutor(cosmeticsHandler);
            cosmeticsCmd.setTabCompleter(cosmeticsHandler);
        }

        // /weapon (aliases: /weapons, /senjata, /evo)
        com.apexsions.core.weapons.WeaponCommand weaponHandler = new com.apexsions.core.weapons.WeaponCommand(this);
        PluginCommand weaponCmd = getCommand("weapon");
        if (weaponCmd != null) {
            weaponCmd.setExecutor(weaponHandler);
            weaponCmd.setTabCompleter(weaponHandler);
        }

        // /rank (aliases: /ranks, /ranklist)
        com.apexsions.core.command.RankCommand rankHandler = new com.apexsions.core.command.RankCommand(this);
        PluginCommand rankCmd = getCommand("rank");
        if (rankCmd != null) {
            rankCmd.setExecutor(rankHandler);
            rankCmd.setTabCompleter(rankHandler);
        }
        PluginCommand ranksCmd = getCommand("ranks");
        if (ranksCmd != null) {
            ranksCmd.setExecutor(rankHandler);
            ranksCmd.setTabCompleter(rankHandler);
        }

        // /vote (aliases: /voting, /votes)
        com.apexsions.core.command.VoteCommand voteHandler = new com.apexsions.core.command.VoteCommand(this);
        PluginCommand voteCmd = getCommand("vote");
        if (voteCmd != null) {
            voteCmd.setExecutor(voteHandler);
            voteCmd.setTabCompleter(voteHandler);
        }
        PluginCommand votingCmd = getCommand("voting");
        if (votingCmd != null) {
            votingCmd.setExecutor(voteHandler);
            votingCmd.setTabCompleter(voteHandler);
        }

        // /daily (aliases: /harian, /checkin, /streak)
        com.apexsions.core.command.DailyCommand dailyHandler = new com.apexsions.core.command.DailyCommand(this);
        PluginCommand dailyCmd = getCommand("daily");
        if (dailyCmd != null) {
            dailyCmd.setExecutor(dailyHandler);
            dailyCmd.setTabCompleter(dailyHandler);
        }

        // /hud (aliases: /hudtoggle, /kompas)
        if (hudPreferenceStore != null && hudManager != null) {
            com.apexsions.core.ui.HudCommand hudHandler = new com.apexsions.core.ui.HudCommand(this, hudPreferenceStore, hudManager);
            PluginCommand hudCmd = getCommand("hud");
            if (hudCmd != null) {
                hudCmd.setExecutor(hudHandler);
                hudCmd.setTabCompleter(hudHandler);
            }
        }

        // /events (aliases: /event, /jadwal)
        com.apexsions.core.command.EventsCommand eventsHandler = new com.apexsions.core.command.EventsCommand(this);
        PluginCommand eventsCmd = getCommand("events");
        if (eventsCmd != null) {
            eventsCmd.setExecutor(eventsHandler);
            eventsCmd.setTabCompleter(eventsHandler);
        }

        // /menu (aliases: /hub, /panduan, /guide)
        if (onboardingManager != null && onboardingHubGUI != null) {
            com.apexsions.core.onboarding.MenuCommand menuHandler = new com.apexsions.core.onboarding.MenuCommand(this, onboardingManager, onboardingHubGUI);
            PluginCommand menuCmd = getCommand("menu");
            if (menuCmd != null) {
                menuCmd.setExecutor(menuHandler);
                menuCmd.setTabCompleter(menuHandler);
            }
        }

        // /enchant (aliases: /customenchant, /apexenchant)
        com.apexsions.core.command.EnchantCommand enchantHandler = new com.apexsions.core.command.EnchantCommand(this);
        PluginCommand enchantCmd = getCommand("enchant");
        if (enchantCmd != null) {
            enchantCmd.setExecutor(enchantHandler);
            enchantCmd.setTabCompleter(enchantHandler);
        }
        PluginCommand customEnchantCmd = getCommand("customenchant");
        if (customEnchantCmd != null) {
            customEnchantCmd.setExecutor(enchantHandler);
            customEnchantCmd.setTabCompleter(enchantHandler);
        }
        PluginCommand apexEnchantCmd = getCommand("apexenchant");
        if (apexEnchantCmd != null) {
            apexEnchantCmd.setExecutor(enchantHandler);
            apexEnchantCmd.setTabCompleter(enchantHandler);
        }

        // /kits (aliases: /kit)
        com.apexsions.core.kit.KitsCommand kitsHandler = new com.apexsions.core.kit.KitsCommand(this);
        PluginCommand kitsCmd = getCommand("kits");
        if (kitsCmd != null) {
            kitsCmd.setExecutor(kitsHandler);
            kitsCmd.setTabCompleter(kitsHandler);
        }
        PluginCommand kitCmd = getCommand("kit");
        if (kitCmd != null) {
            kitCmd.setExecutor(kitsHandler);
            kitCmd.setTabCompleter(kitsHandler);
        }
        PluginCommand kitAdminCmd = getCommand("kitadmin");
        if (kitAdminCmd != null) {
            kitAdminCmd.setExecutor(kitsHandler);
            kitAdminCmd.setTabCompleter(kitsHandler);
        }

        // /sions
        com.apexsions.core.command.SionsCommand sionsHandler = new com.apexsions.core.command.SionsCommand(this, sionsTemporalService);
        PluginCommand sionsCmd = getCommand("sions");
        if (sionsCmd != null) {
            sionsCmd.setExecutor(sionsHandler);
            sionsCmd.setTabCompleter(sionsHandler);
        }

        // /vanish (aliases: /v)
        com.apexsions.core.command.VanishCommand vanishHandler = new com.apexsions.core.command.VanishCommand(this, vanishManager);
        PluginCommand vanishCmd = getCommand("vanish");
        if (vanishCmd != null) {
            vanishCmd.setExecutor(vanishHandler);
            vanishCmd.setTabCompleter(vanishHandler);
        }
        PluginCommand vCmd = getCommand("v");
        if (vCmd != null) {
            vCmd.setExecutor(vanishHandler);
            vCmd.setTabCompleter(vanishHandler);
        }

        // /maintenance
        com.apexsions.core.command.MaintenanceCommand maintenanceHandler = new com.apexsions.core.command.MaintenanceCommand(this);
        PluginCommand maintenanceCmd = getCommand("maintenance");
        if (maintenanceCmd != null) {
            maintenanceCmd.setExecutor(maintenanceHandler);
            maintenanceCmd.setTabCompleter(maintenanceHandler);
        }

        // /claim (aliases: /land, /unclaim, /trust, /untrust, /claiminfo)
        com.apexsions.core.claim.ClaimCommand claimHandler = new com.apexsions.core.claim.ClaimCommand(this, claimManager, claimGUI);
        PluginCommand claimCmd = getCommand("claim");
        if (claimCmd != null) {
            claimCmd.setExecutor(claimHandler);
            claimCmd.setTabCompleter(claimHandler);
        }
        PluginCommand unclaimCmd = getCommand("unclaim");
        if (unclaimCmd != null) {
            unclaimCmd.setExecutor(claimHandler);
            unclaimCmd.setTabCompleter(claimHandler);
        }
        PluginCommand trustCmd = getCommand("trust");
        if (trustCmd != null) {
            trustCmd.setExecutor(claimHandler);
            trustCmd.setTabCompleter(claimHandler);
        }
        PluginCommand untrustCmd = getCommand("untrust");
        if (untrustCmd != null) {
            untrustCmd.setExecutor(claimHandler);
            untrustCmd.setTabCompleter(claimHandler);
        }
        PluginCommand claiminfoCmd = getCommand("claiminfo");
        if (claiminfoCmd != null) {
            claiminfoCmd.setExecutor(claimHandler);
            claiminfoCmd.setTabCompleter(claimHandler);
        }

        // Unified Ban System (/ban, /tempban, /unban, /pardon, /banip, /unbanip, /checkban, /banlist)
        com.apexsions.core.moderation.BanCommand banCommandHandler = new com.apexsions.core.moderation.BanCommand(this, banManager);
        String[] banCmdNames = {"ban", "tempban", "unban", "pardon", "banip", "unbanip", "checkban", "banlist"};
        for (String bCmd : banCmdNames) {
            PluginCommand pCmd = getCommand(bCmd);
            if (pCmd != null) {
                pCmd.setExecutor(banCommandHandler);
                pCmd.setTabCompleter(banCommandHandler);
            }
        }

        // Death Coordinates Command (/deathcoords, /lastdeath, /kor, /cor)
        com.apexsions.core.command.DeathCoordsCommand deathCoordsHandler = new com.apexsions.core.command.DeathCoordsCommand(this);
        PluginCommand deathCoordsCmd = getCommand("deathcoords");
        if (deathCoordsCmd != null) {
            deathCoordsCmd.setExecutor(deathCoordsHandler);
            deathCoordsCmd.setTabCompleter(deathCoordsHandler);
        }

        // Grave / Tombstone Command (/grave, /tombstone, /nisan)
        if (graveManager != null) {
            com.apexsions.core.grave.GraveCommand graveHandler = new com.apexsions.core.grave.GraveCommand(this, graveManager);
            PluginCommand graveCmd = getCommand("grave");
            if (graveCmd != null) {
                graveCmd.setExecutor(graveHandler);
                graveCmd.setTabCompleter(graveHandler);
            }
        }

        // Bounty Command (/bounty, /bounties, /buronan, /headhunt)
        if (bountyManager != null) {
            com.apexsions.core.bounty.BountyCommand bountyHandler = new com.apexsions.core.bounty.BountyCommand(bountyManager);
            PluginCommand bountyCmd = getCommand("bounty");
            if (bountyCmd != null) {
                bountyCmd.setExecutor(bountyHandler);
                bountyCmd.setTabCompleter(bountyHandler);
            }
        }

        // Caravan Command (/caravan, /kafilah, /blackmarket)
        if (caravanManager != null) {
            com.apexsions.core.caravan.CaravanCommand caravanHandler = new com.apexsions.core.caravan.CaravanCommand(caravanManager);
            String[] caravanCmds = {"caravan", "kafilah", "blackmarket"};
            for (String cvCmd : caravanCmds) {
                PluginCommand pCmd = getCommand(cvCmd);
                if (pCmd != null) {
                    pCmd.setExecutor(caravanHandler);
                    pCmd.setTabCompleter(caravanHandler);
                }
            }
        }

        // Container Commands (/sort, /chestsort, /deposit, /quickdeposit)
        if (containerSortManager != null) {
            com.apexsions.core.container.ContainerCommand containerHandler = new com.apexsions.core.container.ContainerCommand(containerSortManager);
            String[] containerCmds = {"sort", "chestsort", "deposit", "quickdeposit"};
            for (String cCmd : containerCmds) {
                PluginCommand pCmd = getCommand(cCmd);
                if (pCmd != null) {
                    pCmd.setExecutor(containerHandler);
                    pCmd.setTabCompleter(containerHandler);
                }
            }
        }

        // Pose Commands (/sit, /lay, /crawl, /pose)
        if (poseManager != null) {
            com.apexsions.core.command.SitCommand sitHandler = new com.apexsions.core.command.SitCommand(this, poseManager);
            PluginCommand sitCmd = getCommand("sit");
            if (sitCmd != null) {
                sitCmd.setExecutor(sitHandler);
                sitCmd.setTabCompleter(sitHandler);
            }

            com.apexsions.core.command.LayCommand layHandler = new com.apexsions.core.command.LayCommand(this, poseManager);
            PluginCommand layCmd = getCommand("lay");
            if (layCmd != null) {
                layCmd.setExecutor(layHandler);
                layCmd.setTabCompleter(layHandler);
            }

            com.apexsions.core.command.CrawlCommand crawlHandler = new com.apexsions.core.command.CrawlCommand(this, poseManager);
            PluginCommand crawlCmd = getCommand("crawl");
            if (crawlCmd != null) {
                crawlCmd.setExecutor(crawlHandler);
                crawlCmd.setTabCompleter(crawlHandler);
            }

            com.apexsions.core.command.PoseCommand poseHandler = new com.apexsions.core.command.PoseCommand(this, poseManager);
            PluginCommand poseCmd = getCommand("pose");
            if (poseCmd != null) {
                poseCmd.setExecutor(poseHandler);
                poseCmd.setTabCompleter(poseHandler);
            }
        }

        // V5.6 Commands: /links, /music, /guide, hidden /apexdialogcb
        if (serverLinksManager != null) {
            PluginCommand linksCmd = getCommand("links");
            if (linksCmd != null) {
                linksCmd.setExecutor(serverLinksManager);
            }
        }
        if (audioManager != null) {
            PluginCommand musicCmd = getCommand("music");
            if (musicCmd != null) {
                musicCmd.setExecutor(audioManager);
                musicCmd.setTabCompleter(audioManager);
            }
        }
        if (nativeDialogManager != null) {
            PluginCommand cbCmd = getCommand("apexdialogcb");
            if (cbCmd != null) {
                cbCmd.setExecutor(nativeDialogManager);
            }
            PluginCommand guideCmd = getCommand("guide");
            if (guideCmd != null) {
                guideCmd.setExecutor((sender, cmd, label, args) -> {
                    if (sender instanceof org.bukkit.entity.Player p) {
                        nativeDialogManager.openWelcomeGuide(p);
                    } else {
                        sender.sendMessage("Guide dialog hanya tersedia untuk pemain.");
                    }
                    return true;
                });
            }
            PluginCommand rulesCmd = getCommand("rules");
            if (rulesCmd != null) {
                rulesCmd.setExecutor((sender, cmd, label, args) -> {
                    if (sender instanceof org.bukkit.entity.Player p) {
                        nativeDialogManager.openRulesDialog(p);
                    } else {
                        sender.sendMessage("Aturan server: https://web.apexsions.com/rules");
                    }
                    return true;
                });
            }
        }
    }

    public static ApexsionsCorePlugin getInstance() { return instance; }

    public com.apexsions.core.pose.PoseManager getPoseManager() { return poseManager; }
    public com.apexsions.core.player.DeathCoordinateManager getDeathCoordinateManager() { return deathCoordinateManager; }
    public com.apexsions.core.grave.GraveManager getGraveManager() { return graveManager; }
    public com.apexsions.core.grave.GraveRepository getGraveRepository() { return graveRepository; }
    public com.apexsions.core.bounty.BountyManager getBountyManager() { return bountyManager; }
    public com.apexsions.core.bounty.BountyRepository getBountyRepository() { return bountyRepository; }
    public com.apexsions.core.stack.MobStackManager getMobStackManager() { return mobStackManager; }
    public com.apexsions.core.nameplate.NameplateManager getNameplateManager() { return nameplateManager; }
    public com.apexsions.core.stack.ItemStackManager getItemStackManager() { return itemStackManager; }
    public com.apexsions.core.container.ContainerSortManager getContainerSortManager() { return containerSortManager; }
    public com.apexsions.core.sleep.SleepManager getSleepManager() { return sleepManager; }
    public com.apexsions.core.vote.VotePartyManager getVotePartyManager() { return votePartyManager; }
    public com.apexsions.core.daily.DailyRewardManager getDailyRewardManager() { return dailyRewardManager; }
    public com.apexsions.core.phase.PhaseGateManager getPhaseGateManager() { return phaseGateManager; }
    public com.apexsions.core.onboarding.OnboardingManager getOnboardingManager() { return onboardingManager; }
    public com.apexsions.core.onboarding.OnboardingHubGUI getOnboardingHubGUI() { return onboardingHubGUI; }
    public com.apexsions.core.integration.EconomyBridge getEconomyBridge() { return economyBridge; }
    public com.apexsions.core.caravan.CaravanManager getCaravanManager() { return caravanManager; }
    public ConfigManager getConfigManager() { return configManager; }
    public DatabaseManager getDatabaseManager() { return databaseManager; }
    public com.apexsions.core.moderation.BanManager getBanManager() { return banManager; }
    public com.apexsions.core.claim.ClaimManager getClaimManager() { return claimManager; }
    public com.apexsions.core.claim.ClaimRepository getClaimRepository() { return claimRepository; }
    public com.apexsions.core.claim.gui.ClaimGUI getClaimGUI() { return claimGUI; }
    public PlayerRepository getPlayerRepository() { return playerRepository; }
    public RegionRepository getRegionRepository() { return regionRepository; }
    public PlayerCache getPlayerCache() { return playerCache; }
    public PlayerDataService getPlayerDataService() { return playerDataService; }
    public RegionManager getRegionManager() { return regionManager; }
    public RegionTeleportService getRegionTeleportService() { return regionTeleportService; }
    public KingdomRtpService getKingdomRtpService() { return kingdomRtpService; }
    public KingdomNavigationGUI getKingdomNavigationGUI() { return kingdomNavigationGUI; }
    public com.apexsions.core.region.gui.ConclaveNavigationGUI getConclaveNavigationGUI() { return conclaveNavigationGUI; }
    public com.apexsions.core.player.MortalEmulationManager getMortalEmulationManager() { return mortalEmulationManager; }
    public RegionSelectionGUI getRegionSelectionGUI() { return regionSelectionGUI; }
    public KingdomProfileGUI getKingdomProfileGUI() { return kingdomProfileGUI; }
    public KingdomTopGUI getKingdomTopGUI() { return kingdomTopGUI; }
    public CombatTagService getCombatTagService() { return combatTagService; }
    public CombatTagService getCombatTagManager() { return combatTagService; }
    public WarManager getWarManager() { return warManager; }
    public WarManager getKingdomWarManager() { return warManager; }
    public com.apexsions.core.warp.WarpManager getWarpManager() { return warpManager; }
    public com.apexsions.core.admin.AdminChatInputManager getAdminChatInputManager() { return adminChatInputManager; }
    public com.apexsions.core.admin.AdminHubManager getAdminHubManager() { return adminHubManager; }
    public com.apexsions.core.rank.RankAnimationManager getRankAnimationManager() { return rankAnimationManager; }
    public com.apexsions.core.title.TitleManager getTitleManager() { return titleManager; }
    public com.apexsions.core.vfx.VfxDisplayManager getVfxDisplayManager() { return vfxDisplayManager; }
    public com.apexsions.core.cosmetics.CosmeticDisplayManager getCosmeticDisplayManager() { return cosmeticDisplayManager; }
    public com.apexsions.core.cosmetics.CosmeticsManager getCosmeticsManager() { return cosmeticsManager; }
    public com.apexsions.core.cosmetics.CosmeticAbilityManager getCosmeticAbilityManager() { return cosmeticAbilityManager; }
    public com.apexsions.core.weapons.LegendaryWeaponManager getLegendaryWeaponManager() { return legendaryWeaponManager; }
    public LevelRewardsGUI getLevelRewardsGUI() { return levelRewardsGUI; }
    public com.apexsions.core.region.gui.MilestoneRewardPreviewGUI getMilestoneRewardPreviewGUI() { return milestoneRewardPreviewGUI; }
    public com.apexsions.core.region.gui.StandardLevelRewardPreviewGUI getStandardLevelRewardPreviewGUI() { return standardLevelRewardPreviewGUI; }
    public XpGuideGUI getXpGuideGUI() { return xpGuideGUI; }
    public LevelFormula getLevelFormula() { return levelFormula; }
    public LevelTitleResolver getLevelTitleResolver() { return levelTitleResolver; }
    public LevelManager getLevelManager() { return levelManager; }
    public RewardManager getRewardManager() { return rewardManager; }
    public XpSourceRegistry getXpSourceRegistry() { return xpSourceRegistry; }
    public XpService getXpService() { return xpService; }
    public ChatFormatter getChatFormatter() { return chatFormatter; }
    public LuckPermsHook getLuckPermsHook() { return luckPermsHook; }
    public VaultHook getVaultHook() { return vaultHook; }
    public PlaceholderApiHook getPlaceholderApiHook() { return placeholderApiHook; }
    public EssentialsHook getEssentialsHook() { return essentialsHook; }
    public BlueMapHook getBlueMapHook() { return blueMapHook; }
    public CitizensHook getCitizensHook() { return citizensHook; }
    public FileConfiguration getXpConfig() { return configManager.getXpConfig(); }
    public FileConfiguration getRewardsConfig() { return configManager.getRewardsConfig(); }
    public FileConfiguration getMessagesConfig() { return configManager.getMessagesConfig(); }
    public FileConfiguration getGuiConfig() { return configManager.getGuiConfig(); }
    public FileConfiguration getChatConfig() { return configManager.getChatConfig(); }
    public TerritoryListener getTerritoryListener() { return territoryListener; }
    public com.apexsions.core.motd.MotdManager getMotdManager() { return motdManager; }
    public com.apexsions.core.maintenance.MaintenanceManager getMaintenanceManager() { return maintenanceManager; }
    public com.apexsions.core.kit.KitManager getKitManager() { return kitManager; }
    public com.apexsions.core.kingdom.KingdomBuffManager getKingdomBuffManager() { return kingdomBuffManager; }
    public com.apexsions.core.kit.KitArmorSetListener getKitArmorSetListener() { return kitArmorSetListener; }
    public com.apexsions.core.integration.web.WebBridgeService getWebBridgeService() { return webBridgeService; }
    public com.apexsions.core.sions.SionsTemporalService getSionsTemporalService() { return sionsTemporalService; }
    public com.apexsions.core.vanish.VanishManager getVanishManager() { return vanishManager; }
    public com.apexsions.core.resourcepack.ResourcePackTracker getResourcePackTracker() { return resourcePackTracker; }
    public com.apexsions.core.ui.HudPreferenceStore getHudPreferenceStore() { return hudPreferenceStore; }
    public com.apexsions.core.ui.ApexsionsHudManager getHudManager() { return hudManager; }
    public com.apexsions.core.ui.TooltipStyleManager getTooltipStyleManager() { return tooltipStyleManager; }
    public com.apexsions.core.ui.ActionBarArbiter getActionBarArbiter() { return actionBarArbiter; }
    public com.apexsions.core.ui.ApexsionsAudioManager getAudioManager() { return audioManager; }
    public com.apexsions.core.ui.NativeToastManager getNativeToastManager() { return nativeToastManager; }
    public com.apexsions.core.ui.NativeDialogManager getNativeDialogManager() { return nativeDialogManager; }
    public com.apexsions.core.kiosk.WorldKioskManager getWorldKioskManager() { return worldKioskManager; }
    public com.apexsions.core.ui.FloatingCombatTextManager getFloatingCombatTextManager() { return floatingCombatTextManager; }
    public com.apexsions.core.ui.CombatHudService getCombatHudService() { return combatHudService; }
    public com.apexsions.core.ui.ServerLinksManager getServerLinksManager() { return serverLinksManager; }
    public com.apexsions.core.ui.ScreenChoreographer getScreenChoreographer() { return screenChoreographer; }
    public com.apexsions.core.level.stat.PlayerAttributeService getPlayerAttributeService() { return playerAttributeService; }
    public com.apexsions.core.security.MovementSecurityListener getMovementSecurityListener() { return movementSecurityListener; }
    public com.apexsions.core.security.AuthSecurityGateKeeper getAuthSecurityGateKeeper() { return authSecurityGateKeeper; }
    public com.apexsions.core.security.CombatSecurityListener getCombatSecurityListener() { return combatSecurityListener; }
    public com.apexsions.core.security.PacketExploitListener getPacketExploitListener() { return packetExploitListener; }
    public com.apexsions.core.security.PluginSecurityListener getPluginSecurityListener() { return pluginSecurityListener; }
    public ApexsionsCoreAPI getApi() { return api; }

    private void registerBattlePassEventListener() {
        try {
            Class<?> eventClass = Class.forName("com.apexsions.battlepass.api.event.BattlePassLevelUpEvent");
            Class<? extends org.bukkit.event.Event> bukkitEventClass = eventClass.asSubclass(org.bukkit.event.Event.class);
            getServer().getPluginManager().registerEvent(
                bukkitEventClass,
                new org.bukkit.event.Listener() {},
                org.bukkit.event.EventPriority.MONITOR,
                (l, event) -> {
                    try {
                        org.bukkit.entity.Player p = (org.bukkit.entity.Player) event.getClass().getMethod("getPlayer").invoke(event);
                        if (p != null && webBridgeService != null) {
                            webBridgeService.syncPlayerAsync(p);
                        }
                    } catch (Throwable ignored) {}
                },
                this,
                true
            );
            getLogger().info("[WebBridge] Dynamic BattlePass level-up listener hooked successfully.");
        } catch (Throwable ignored) {}
    }

    /**
     * Paper 1.20.6+ / 26.2 enforces a default cap of 128 custom plugin channels per connection.
     * Modern client mods (Fabric modpacks, Lunar, Badlion, Geyser) frequently exceed this limit,
     * triggering "Cannot register channel. Too many channels registered!".
     * This ensures the limit is bypassed seamlessly at startup and runtime.
     */
    private void applyDisableChannelLimit() {
        try {
            if (System.getProperty("paper.disableChannelLimit") == null) {
                System.setProperty("paper.disableChannelLimit", "true");
            }
        } catch (Throwable ignored) {}

        try {
            Class<?> bridgeClass = Class.forName("io.papermc.paper.connection.PluginMessageBridgeImpl");
            java.lang.reflect.Field field = bridgeClass.getDeclaredField("DISABLE_CHANNEL_LIMIT");
            Class<?> unsafeClass = Class.forName("sun.misc.Unsafe");
            java.lang.reflect.Field unsafeField = unsafeClass.getDeclaredField("theUnsafe");
            unsafeField.setAccessible(true);
            Object unsafe = unsafeField.get(null);
            java.lang.reflect.Method staticFieldBase = unsafeClass.getMethod("staticFieldBase", java.lang.reflect.Field.class);
            java.lang.reflect.Method staticFieldOffset = unsafeClass.getMethod("staticFieldOffset", java.lang.reflect.Field.class);
            java.lang.reflect.Method putBoolean = unsafeClass.getMethod("putBoolean", Object.class, long.class, boolean.class);
            Object base = staticFieldBase.invoke(unsafe, field);
            long offset = ((Number) staticFieldOffset.invoke(unsafe, field)).longValue();
            putBoolean.invoke(unsafe, base, offset, true);
        } catch (Throwable ignored) {}
    }
}
