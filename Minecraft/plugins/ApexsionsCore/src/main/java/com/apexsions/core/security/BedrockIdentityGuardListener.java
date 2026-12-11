package com.apexsions.core.security;

import com.apexsions.core.ApexsionsCorePlugin;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.jetbrains.annotations.NotNull;

import java.lang.reflect.Method;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Defense-in-depth identity guard preventing non-Floodgate (Java) connections from
 * spoofing Bedrock usernames (Floodgate prefix '.' / '*' or invalid Java characters).
 *
 * Works alongside AuthMe's strict allowedNicknameCharacters regex, FloodPass (Bedrock auto-login),
 * and FastLoginPlus (Java Premium auto-login).
 */
public class BedrockIdentityGuardListener implements Listener {

    private static final Pattern STRICT_JAVA_USERNAME = Pattern.compile("^[a-zA-Z0-9_]{3,16}$");
    private final ApexsionsCorePlugin plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public BedrockIdentityGuardListener(@NotNull ApexsionsCorePlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPreLogin(@NotNull AsyncPlayerPreLoginEvent event) {
        if (event.getLoginResult() != AsyncPlayerPreLoginEvent.Result.ALLOWED) {
            return;
        }

        UUID uuid = event.getUniqueId();
        String name = event.getName();
        if (name == null || name.isEmpty()) {
            event.disallow(
                    AsyncPlayerPreLoginEvent.Result.KICK_OTHER,
                    mm.deserialize("<red>Username tidak valid.</red>")
            );
            return;
        }

        if (isVerifiedFloodgatePlayer(uuid)) {
            return;
        }

        if (isBedrockPrefixed(name)) {
            plugin.getLogger().warning("[AuthGuard] Blocked non-Floodgate Java connection attempting Bedrock-prefixed username: " + name);
            event.disallow(
                    AsyncPlayerPreLoginEvent.Result.KICK_OTHER,
                    mm.deserialize("<red>Username dengan awalan Bedrock (.) hanya untuk pemain Bedrock Edition.</red>\n<gray>Gunakan username Java yang valid (3-16 karakter: huruf, angka, atau _).</gray>")
            );
            return;
        }

        if (!isValidJavaUsername(name)) {
            plugin.getLogger().warning("[AuthGuard] Blocked invalid Java username: " + name);
            event.disallow(
                    AsyncPlayerPreLoginEvent.Result.KICK_OTHER,
                    mm.deserialize("<red>Username Java tidak valid.</red>\n<gray>Gunakan 3-16 karakter (huruf, angka, atau garis bawah _).</gray>")
            );
        }
    }

    public static boolean isBedrockPrefixed(@NotNull String username) {
        return username.startsWith(".") || username.startsWith("*");
    }

    public static boolean isValidJavaUsername(@NotNull String username) {
        return STRICT_JAVA_USERNAME.matcher(username).matches();
    }

    /**
     * Checks whether the UUID belongs to a cryptographically verified Floodgate Bedrock session.
     * Floodgate assigns UUIDs with MSB == 0 (00000000-0000-0000-xxxx-xxxxxxxxxxxx) and registers
     * them in FloodgateApi before AsyncPlayerPreLoginEvent completes.
     */
    static boolean isVerifiedFloodgatePlayer(@NotNull UUID uuid) {
        try {
            Class<?> apiClass = Class.forName("org.geysermc.floodgate.api.FloodgateApi");
            Method getInstance = apiClass.getMethod("getInstance");
            Object api = getInstance.invoke(null);
            if (api != null) {
                Method isFloodgate = apiClass.getMethod("isFloodgatePlayer", UUID.class);
                Object res = isFloodgate.invoke(api, uuid);
                if (Boolean.TRUE.equals(res)) {
                    return true;
                }
            }
        } catch (Throwable ignored) {
            // Floodgate not present on classpath (e.g. unit tests)
        }
        return uuid.getMostSignificantBits() == 0L;
    }
}
