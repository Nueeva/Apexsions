package com.apexsions.core.ui;

import com.apexsions.core.ApexsionsCorePlugin;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.io.IOException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

/**
 * Thread-safe per-player V5.5 HUD & Visual Preferences store (/hud).
 * Persists asynchronously during gameplay and flushes synchronously during onDisable().
 */
public class HudPreferenceStore {

    public static final class Prefs {
        private boolean compassEnabled = true;
        private boolean clockEnabled = true;
        private boolean regionEnabled = true;
        private boolean bannerEnabled = true;
        private boolean currencyIconsEnabled = true;
        private boolean chatEmojiEnabled = true;
        // V5.6 Native Java RPG UX preferences (all default true for zero-surprise rollout)
        private boolean damageNumbersEnabled = true;
        private boolean toastsEnabled = true;
        private boolean combatBarEnabled = true;
        private boolean musicEnabled = true;
        private boolean nativeDialogsEnabled = true;

        public boolean isCompassEnabled() { return compassEnabled; }
        public void setCompassEnabled(boolean v) { this.compassEnabled = v; }

        public boolean isClockEnabled() { return clockEnabled; }
        public void setClockEnabled(boolean v) { this.clockEnabled = v; }

        public boolean isRegionEnabled() { return regionEnabled; }
        public void setRegionEnabled(boolean v) { this.regionEnabled = v; }

        public boolean isBannerEnabled() { return bannerEnabled; }
        public void setBannerEnabled(boolean v) { this.bannerEnabled = v; }

        public boolean isCurrencyIconsEnabled() { return currencyIconsEnabled; }
        public void setCurrencyIconsEnabled(boolean v) { this.currencyIconsEnabled = v; }

        public boolean isChatEmojiEnabled() { return chatEmojiEnabled; }
        public void setChatEmojiEnabled(boolean v) { this.chatEmojiEnabled = v; }

        public boolean isDamageNumbersEnabled() { return damageNumbersEnabled; }
        public void setDamageNumbersEnabled(boolean v) { this.damageNumbersEnabled = v; }

        public boolean isToastsEnabled() { return toastsEnabled; }
        public void setToastsEnabled(boolean v) { this.toastsEnabled = v; }

        public boolean isCombatBarEnabled() { return combatBarEnabled; }
        public void setCombatBarEnabled(boolean v) { this.combatBarEnabled = v; }

        public boolean isMusicEnabled() { return musicEnabled; }
        public void setMusicEnabled(boolean v) { this.musicEnabled = v; }

        public boolean isNativeDialogsEnabled() { return nativeDialogsEnabled; }
        public void setNativeDialogsEnabled(boolean v) { this.nativeDialogsEnabled = v; }

        public boolean isMinimalMode() {
            return !compassEnabled && !clockEnabled && !regionEnabled && !bannerEnabled
                    && !damageNumbersEnabled && !combatBarEnabled;
        }

        public void setMinimalMode(boolean minimal) {
            boolean enabled = !minimal;
            this.compassEnabled = enabled;
            this.clockEnabled = enabled;
            this.regionEnabled = enabled;
            this.bannerEnabled = enabled;
            this.damageNumbersEnabled = enabled;
            this.combatBarEnabled = enabled;
        }

        public boolean hasTopBarEnabled() {
            return compassEnabled || clockEnabled || regionEnabled;
        }

        public String signature() {
            return (compassEnabled ? "1" : "0")
                    + (clockEnabled ? "1" : "0")
                    + (regionEnabled ? "1" : "0")
                    + (bannerEnabled ? "1" : "0")
                    + (currencyIconsEnabled ? "1" : "0")
                    + (chatEmojiEnabled ? "1" : "0")
                    + (damageNumbersEnabled ? "1" : "0")
                    + (toastsEnabled ? "1" : "0")
                    + (combatBarEnabled ? "1" : "0")
                    + (musicEnabled ? "1" : "0")
                    + (nativeDialogsEnabled ? "1" : "0");
        }
    }

    private final ApexsionsCorePlugin plugin;
    private final File file;
    private final Map<UUID, Prefs> cache = new ConcurrentHashMap<>();
    private final Object ioLock = new Object();

    public HudPreferenceStore(@NotNull ApexsionsCorePlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "hud-preferences.yml");
        load();
    }

    /** Testing constructor without Bukkit plugin lifecycle. */
    public HudPreferenceStore(@NotNull File file) {
        this.plugin = null;
        this.file = file;
        load();
    }

    public @NotNull Prefs get(@NotNull UUID uuid) {
        return cache.computeIfAbsent(uuid, k -> new Prefs());
    }

    public void reset(@NotNull UUID uuid) {
        cache.put(uuid, new Prefs());
        saveAsync();
    }

    public void saveAsync() {
        if (plugin != null && plugin.isEnabled() && Bukkit.getServer() != null) {
            Bukkit.getScheduler().runTaskAsynchronously(plugin, this::saveSync);
        } else {
            saveSync();
        }
    }

    public void saveSync() {
        synchronized (ioLock) {
            YamlConfiguration yaml = new YamlConfiguration();
            for (Map.Entry<UUID, Prefs> entry : cache.entrySet()) {
                String base = "players." + entry.getKey();
                Prefs p = entry.getValue();
                yaml.set(base + ".compass", p.isCompassEnabled());
                yaml.set(base + ".clock", p.isClockEnabled());
                yaml.set(base + ".region", p.isRegionEnabled());
                yaml.set(base + ".banner", p.isBannerEnabled());
                yaml.set(base + ".currency_icons", p.isCurrencyIconsEnabled());
                yaml.set(base + ".chat_emoji", p.isChatEmojiEnabled());
                yaml.set(base + ".damage_numbers", p.isDamageNumbersEnabled());
                yaml.set(base + ".toasts", p.isToastsEnabled());
                yaml.set(base + ".combat_bar", p.isCombatBarEnabled());
                yaml.set(base + ".music", p.isMusicEnabled());
                yaml.set(base + ".native_dialogs", p.isNativeDialogsEnabled());
            }
            try {
                File parent = file.getParentFile();
                if (parent != null && !parent.exists()) {
                    parent.mkdirs();
                }
                yaml.save(file);
            } catch (IOException e) {
                if (plugin != null) {
                    plugin.getLogger().log(Level.WARNING, "Gagal menyimpan hud-preferences.yml", e);
                }
            }
        }
    }

    public void load() {
        synchronized (ioLock) {
            if (!file.exists()) return;
            YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
            ConfigurationSection sec = yaml.getConfigurationSection("players");
            if (sec == null) return;
            for (String key : sec.getKeys(false)) {
                try {
                    UUID uuid = UUID.fromString(key);
                    ConfigurationSection ps = sec.getConfigurationSection(key);
                    if (ps == null) continue;
                    Prefs p = new Prefs();
                    p.setCompassEnabled(ps.getBoolean("compass", true));
                    p.setClockEnabled(ps.getBoolean("clock", true));
                    p.setRegionEnabled(ps.getBoolean("region", true));
                    p.setBannerEnabled(ps.getBoolean("banner", true));
                    p.setCurrencyIconsEnabled(ps.getBoolean("currency_icons", true));
                    p.setChatEmojiEnabled(ps.getBoolean("chat_emoji", true));
                    p.setDamageNumbersEnabled(ps.getBoolean("damage_numbers", true));
                    p.setToastsEnabled(ps.getBoolean("toasts", true));
                    p.setCombatBarEnabled(ps.getBoolean("combat_bar", true));
                    p.setMusicEnabled(ps.getBoolean("music", true));
                    p.setNativeDialogsEnabled(ps.getBoolean("native_dialogs", true));
                    cache.put(uuid, p);
                } catch (IllegalArgumentException ignored) {
                    // Ignore malformed UUID keys
                }
            }
        }
    }
}
