package com.apexsions.core.onboarding;

import com.apexsions.core.ApexsionsCorePlugin;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;
import java.util.logging.Level;

/**
 * Contextual ("Just-in-Time") onboarding &amp; guide compass manager for ApexsionsCore.
 * Mirrors the proven {@code FishingTutorialService} UX pattern: never dumps walls of text,
 * teaches one core action at the exact moment the player encounters it, and persists completion
 * per player in {@code onboarding.yml} with safe synchronous flush on shutdown.
 */
public class OnboardingManager {

    public static final String STEP_WELCOME = "welcome";
    public static final String STEP_CHOSE_KINGDOM = "chose_kingdom";
    public static final String STEP_FIRST_MENU = "first_menu";
    public static final String STEP_FIRST_BUILD = "first_build";
    public static final String STEP_FIRST_LEVELUP = "first_levelup";
    public static final String STEP_FIRST_DEATH = "first_death";

    public static final List<String> ALL_STEPS = List.of(
            STEP_WELCOME,
            STEP_CHOSE_KINGDOM,
            STEP_FIRST_MENU,
            STEP_FIRST_BUILD,
            STEP_FIRST_LEVELUP,
            STEP_FIRST_DEATH
    );

    private static final int DEFAULT_COMPASS_SLOT = 8; // Hotbar slot 9

    private final @Nullable ApexsionsCorePlugin plugin;
    private final File storageFile;
    private final NamespacedKey compassPdcKey;
    private final Supplier<ItemStack> compassStackFactory;
    private final MiniMessage mm = MiniMessage.miniMessage();
    private final Map<UUID, Set<String>> completedSteps = new ConcurrentHashMap<>();
    private final AtomicBoolean saveScheduled = new AtomicBoolean(false);

    public OnboardingManager(@NotNull ApexsionsCorePlugin plugin) {
        this(plugin, new File(plugin.getDataFolder(), "onboarding.yml"),
                new NamespacedKey(plugin, "onboarding_compass"),
                () -> new ItemStack(Material.COMPASS));
    }

    /**
     * Test-friendly constructor accepting an explicit YAML storage file, NamespacedKey, and ItemStack factory.
     */
    public OnboardingManager(@Nullable ApexsionsCorePlugin plugin,
                             @NotNull File storageFile,
                             @NotNull NamespacedKey compassPdcKey,
                             @NotNull Supplier<ItemStack> compassStackFactory) {
        this.plugin = plugin;
        this.storageFile = storageFile;
        this.compassPdcKey = compassPdcKey;
        this.compassStackFactory = compassStackFactory;
        load();
    }

    public boolean isEnabled() {
        FileConfiguration cfg = getMainConfig();
        return cfg == null || cfg.getBoolean("onboarding.enabled", true);
    }

    public boolean isContextualTipsEnabled() {
        FileConfiguration cfg = getMainConfig();
        return isEnabled() && (cfg == null || cfg.getBoolean("onboarding.contextual-tips", true));
    }

    public boolean isGiveCompassOnFirstJoin() {
        FileConfiguration cfg = getMainConfig();
        return isEnabled() && (cfg == null || cfg.getBoolean("onboarding.give-compass-on-first-join", true));
    }

    private @Nullable FileConfiguration getMainConfig() {
        if (plugin == null || plugin.getConfigManager() == null) {
            return null;
        }
        return plugin.getConfigManager().getMainConfig();
    }

    public synchronized void load() {
        completedSteps.clear();
        if (!storageFile.exists()) {
            return;
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(storageFile);
        ConfigurationSection section = yaml.getConfigurationSection("players");
        if (section == null) {
            return;
        }
        for (String key : section.getKeys(false)) {
            try {
                UUID uuid = UUID.fromString(key);
                List<String> steps = section.getStringList(key + ".steps");
                if (!steps.isEmpty()) {
                    Set<String> set = ConcurrentHashMap.newKeySet();
                    set.addAll(steps);
                    completedSteps.put(uuid, set);
                }
            } catch (IllegalArgumentException ignored) {
                // Skip malformed UUID entries
            }
        }
    }

    public synchronized void saveSync() {
        YamlConfiguration yaml = new YamlConfiguration();
        for (Map.Entry<UUID, Set<String>> entry : completedSteps.entrySet()) {
            if (!entry.getValue().isEmpty()) {
                List<String> sorted = new ArrayList<>(entry.getValue());
                Collections.sort(sorted);
                yaml.set("players." + entry.getKey() + ".steps", sorted);
            }
        }
        try {
            File parent = storageFile.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }
            yaml.save(storageFile);
        } catch (IOException e) {
            if (plugin != null) {
                plugin.getLogger().log(Level.WARNING, "Failed to save onboarding.yml", e);
            }
        }
    }

    private void scheduleSave() {
        if (plugin == null || !plugin.isEnabled()) {
            saveSync();
            return;
        }
        if (saveScheduled.compareAndSet(false, true)) {
            Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
                try {
                    saveSync();
                } finally {
                    saveScheduled.set(false);
                }
            });
        }
    }

    public boolean hasCompleted(@NotNull UUID playerId, @NotNull String stepId) {
        Set<String> set = completedSteps.get(playerId);
        return set != null && set.contains(stepId);
    }

    public boolean markCompleted(@NotNull UUID playerId, @NotNull String stepId) {
        Set<String> set = completedSteps.computeIfAbsent(playerId, k -> ConcurrentHashMap.newKeySet());
        if (set.add(stepId)) {
            scheduleSave();
            return true;
        }
        return false;
    }

    public int getCompletedCount(@NotNull UUID playerId) {
        Set<String> set = completedSteps.get(playerId);
        return set == null ? 0 : set.size();
    }

    // ------------------------------------------------------------------
    // Guide Compass (PDC-tagged, Bedrock-friendly)
    // ------------------------------------------------------------------

    public ItemStack createGuideCompass() {
        ItemStack item = compassStackFactory.get();
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(mm.deserialize("<#f5c542><bold>Kompas Panduan Apexsions</bold></#f5c542>"));
            meta.lore(List.of(
                    mm.deserialize("<gray>Klik Kanan untuk membuka <yellow>Menu Utama</yellow>.</gray>"),
                    mm.deserialize("<gray>Akses kerajaan, klaim, pasar & hadiah tanpa hafal command.</gray>"),
                    Component.empty(),
                    mm.deserialize("<dark_gray>Hilang? Ketik <white>/menu compass</white> atau <white>/menu</white>.</dark_gray>")
            ));
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
            meta.getPersistentDataContainer().set(compassPdcKey, PersistentDataType.BYTE, (byte) 1);
            item.setItemMeta(meta);
        }
        return item;
    }

    public boolean isGuideCompass(@Nullable ItemStack item) {
        if (item == null || item.getType() != Material.COMPASS) {
            return false;
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return false;
        }
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        return pdc.has(compassPdcKey, PersistentDataType.BYTE);
    }

    public boolean hasGuideCompass(@NotNull Player player) {
        PlayerInventory inv = player.getInventory();
        for (ItemStack stack : inv.getContents()) {
            if (isGuideCompass(stack)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Grants the Guide Compass without ever overwriting an existing player item.
     * Prefers hotbar slot 9 (index 8) when empty, otherwise uses the first free slot.
     */
    public boolean giveGuideCompassIfMissing(@NotNull Player player) {
        if (hasGuideCompass(player)) {
            return false;
        }
        PlayerInventory inv = player.getInventory();
        ItemStack compass = createGuideCompass();
        ItemStack slotItem = inv.getItem(DEFAULT_COMPASS_SLOT);
        if (slotItem == null || slotItem.getType() == Material.AIR) {
            inv.setItem(DEFAULT_COMPASS_SLOT, compass);
            return true;
        }
        if (inv.firstEmpty() != -1) {
            inv.addItem(compass);
            return true;
        }
        return false;
    }

    // ------------------------------------------------------------------
    // Contextual Just-in-Time Tips (1 crisp line, once per lifetime)
    // ------------------------------------------------------------------

    public void triggerWelcome(@NotNull Player player) {
        if (!isEnabled()) {
            return;
        }
        if (!markCompleted(player.getUniqueId(), STEP_WELCOME)) {
            return;
        }
        boolean gaveCompass = isGiveCompassOnFirstJoin() && giveGuideCompassIfMissing(player);
        if (gaveCompass) {
            player.sendMessage(mm.deserialize(
                    "<#f5c542>Panduan</#f5c542> <dark_gray>·</dark_gray> <gray>Klik kanan <yellow>Kompas Panduan</yellow> di hotbar atau ketik <white>/menu</white> untuk membuka semua fitur. </gray><gold><click:run_command:'/menu'><hover:show_text:'<yellow>Klik untuk membuka Menu Utama</yellow>'>[Buka Menu]</hover></click></gold>"));
        } else {
            player.sendMessage(mm.deserialize(
                    "<#f5c542>Panduan</#f5c542> <dark_gray>·</dark_gray> <gray>Buka <white>/menu</white> kapan saja untuk pilih kerajaan, klaim lahan, dan hadiah harian. </gray><gold><click:run_command:'/menu'><hover:show_text:'<yellow>Klik untuk membuka Menu Utama</yellow>'>[Buka Menu]</hover></click></gold>"));
        }
        playTipSound(player, 1.35f);
    }

    public void triggerAfterKingdomChoose(@NotNull Player player) {
        if (!isContextualTipsEnabled()) {
            return;
        }
        if (!markCompleted(player.getUniqueId(), STEP_CHOSE_KINGDOM)) {
            return;
        }
        player.sendMessage(mm.deserialize(
                "<#f5c542>Tips</#f5c542> <dark_gray>·</dark_gray> <gray>Langkah awal: ketik <yellow>/rtp</yellow> untuk cari lahan di wilayah kerajaanmu, lalu lindungi markas dengan <yellow>/claim</yellow>!</gray>"));
        playTipSound(player, 1.45f);
    }

    public void triggerFirstMenuOpen(@NotNull Player player) {
        if (!isContextualTipsEnabled()) {
            return;
        }
        if (!markCompleted(player.getUniqueId(), STEP_FIRST_MENU)) {
            return;
        }
        player.sendMessage(mm.deserialize(
                "<#f5c542>Tips</#f5c542> <dark_gray>·</dark_gray> <gray>Jangan lupa klaim hadiah harian di <yellow>/daily</yellow> dan coba memancing 3D lewat <aqua>/fish</aqua>!</gray>"));
        playTipSound(player, 1.5f);
    }

    public void triggerFirstWildernessBuild(@NotNull Player player) {
        if (!isContextualTipsEnabled()) {
            return;
        }
        if (!markCompleted(player.getUniqueId(), STEP_FIRST_BUILD)) {
            return;
        }
        player.sendMessage(mm.deserialize(
                "<#f5c542>Tips</#f5c542> <dark_gray>·</dark_gray> <gray>Mulai membangun markas? Ketik <yellow>/claim</yellow> agar bangunan dan petimu aman dari pemain lain!</gray>"));
        playTipSound(player, 1.4f);
    }

    public void triggerFirstLevelUp(@NotNull Player player, int newLevel) {
        if (!isContextualTipsEnabled()) {
            return;
        }
        if (!markCompleted(player.getUniqueId(), STEP_FIRST_LEVELUP)) {
            return;
        }
        player.sendMessage(mm.deserialize(
                "<#f5c542>Tips</#f5c542> <dark_gray>·</dark_gray> <gray>Selamat mencapai <gold>Lv." + newLevel + "</gold>! Buka <yellow>/level</yellow> untuk cek hadiah milestone & pertumbuhan stat RPG-mu.</gray>"));
        playTipSound(player, 1.55f);
    }

    public void triggerFirstDeathRespawn(@NotNull Player player) {
        if (!isContextualTipsEnabled()) {
            return;
        }
        if (!markCompleted(player.getUniqueId(), STEP_FIRST_DEATH)) {
            return;
        }
        player.sendMessage(mm.deserialize(
                "<#f5c542>Tips</#f5c542> <dark_gray>·</dark_gray> <gray>Barang kematianmu aman di <yellow>Nisan (/grave)</yellow>! Cek lokasi terakhirmu lewat <yellow>/deathcoords</yellow>.</gray>"));
        playTipSound(player, 1.25f);
    }

    private void playTipSound(@NotNull Player player, float pitch) {
        if (player.getLocation() != null) {
            player.playSound(player.getLocation(), "minecraft:block.note_block.chime", 0.45f, pitch);
        }
    }
}
