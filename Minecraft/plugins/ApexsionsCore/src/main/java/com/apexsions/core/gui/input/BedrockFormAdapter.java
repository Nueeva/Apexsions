package com.apexsions.core.gui.input;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Adapter to safely interact with Geyser / Floodgate on Bedrock Edition.
 * Uses reflection so Floodgate is an optional soft-dependency at compile-time and runtime.
 */
public class BedrockFormAdapter {

    private static Boolean floodgateAvailable = null;

    public static boolean isFloodgatePresent() {
        if (floodgateAvailable == null) {
            try {
                Class.forName("org.geysermc.floodgate.api.FloodgateApi");
                floodgateAvailable = true;
            } catch (ClassNotFoundException e) {
                floodgateAvailable = false;
            }
        }
        return floodgateAvailable;
    }

    public static boolean isBedrockPlayer(Player player) {
        if (player == null) return false;

        // Layer 1: Official Floodgate API check
        if (isFloodgatePresent()) {
            try {
                Class<?> apiClass = Class.forName("org.geysermc.floodgate.api.FloodgateApi");
                Method getInstance = apiClass.getMethod("getInstance");
                Object api = getInstance.invoke(null);
                Method isFloodgate = apiClass.getMethod("isFloodgatePlayer", UUID.class);
                Boolean isBedrock = (Boolean) isFloodgate.invoke(api, player.getUniqueId());
                if (Boolean.TRUE.equals(isBedrock)) {
                    return true;
                }
            } catch (Throwable ignored) {}
        }

        // Layer 2: Username prefix check (Floodgate default '.' prefix configured on server)
        if (player.getName().startsWith(".")) {
            return true;
        }

        // Layer 3: Floodgate UUID format check (Floodgate Bedrock UUIDs have most-significant bits set to 0)
        if (player.getUniqueId().getMostSignificantBits() == 0L) {
            return true;
        }

        return false;
    }

    public static boolean isBedrockPlayer(UUID uuid, String username) {
        if (username != null && username.startsWith(".")) {
            return true;
        }
        if (uuid != null && uuid.getMostSignificantBits() == 0L) {
            return true;
        }
        if (isFloodgatePresent() && uuid != null) {
            try {
                Class<?> apiClass = Class.forName("org.geysermc.floodgate.api.FloodgateApi");
                Object api = apiClass.getMethod("getInstance").invoke(null);
                Boolean isBedrock = (Boolean) apiClass.getMethod("isFloodgatePlayer", UUID.class).invoke(api, uuid);
                if (Boolean.TRUE.equals(isBedrock)) {
                    return true;
                }
            } catch (Throwable ignored) {}
        }
        return false;
    }

    /**
     * Resolves the Bedrock XUID for a player via the Floodgate API, used by the
     * web platform to render the real Bedrock skin (Geyser skin API).
     * Returns null for Java players or when Floodgate is unavailable.
     */
    public static String getBedrockXuid(Player player) {
        if (player == null || !isFloodgatePresent()) {
            return null;
        }
        try {
            Class<?> apiClass = Class.forName("org.geysermc.floodgate.api.FloodgateApi");
            Object api = apiClass.getMethod("getInstance").invoke(null);
            Object floodgatePlayer = apiClass.getMethod("getPlayer", UUID.class).invoke(api, player.getUniqueId());
            if (floodgatePlayer == null) {
                return null;
            }
            Object xuid = floodgatePlayer.getClass().getMethod("getXuid").invoke(floodgatePlayer);
            return xuid != null ? xuid.toString() : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    /**
     * Opens a Bedrock native CustomForm modal with a text input box.
     */
    public static boolean openInputForm(Plugin plugin, Player player, String title, String prompt, String defaultText, Consumer<String> onInput, Runnable onCancel) {
        if (!isBedrockPlayer(player)) return false;

        try {
            Class<?> apiClass = Class.forName("org.geysermc.floodgate.api.FloodgateApi");
            Object api = apiClass.getMethod("getInstance").invoke(null);

            // Cumulus CustomForm Builder
            Class<?> customFormClass = Class.forName("org.geysermc.cumulus.form.CustomForm");
            Method builderMethod = customFormClass.getMethod("builder");
            Object builder = builderMethod.invoke(null);

            // Strip MiniMessage tags cleanly since Cumulus Forms only support plain text / § codes
            String cleanTitle = stripMiniMessage(title != null ? title : "Input Diperlukan");
            String cleanPrompt = stripMiniMessage(prompt != null ? prompt : "Masukkan nilai:");
            String cleanDefault = stripMiniMessage(defaultText != null ? defaultText : "");

            // Set title
            builder.getClass().getMethod("title", String.class).invoke(builder, cleanTitle);

            // Set text input field (Cumulus 1.1+ uses 3-arg input(label, placeholder, defaultText))
            try {
                builder.getClass().getMethod("input", String.class, String.class, String.class)
                        .invoke(builder, cleanPrompt, cleanDefault, cleanDefault);
            } catch (NoSuchMethodException legacy) {
                builder.getClass().getMethod("input", String.class, String.class, String.class, String.class)
                        .invoke(builder, "input_field", cleanPrompt, cleanDefault, cleanDefault);
            }

            // Set valid result handler
            java.lang.reflect.InvocationHandler validHandler = (proxy, method, args) -> {
                if (method.getName().equals("accept") || method.getName().equals("handle")) {
                    Object response = args[0];
                    if (response != null) {
                        String value = null;
                        try {
                            Method asInputInt = response.getClass().getMethod("asInput", int.class);
                            value = (String) asInputInt.invoke(response, 0);
                        } catch (NoSuchMethodException legacy) {
                            try {
                                Method asInputStr = response.getClass().getMethod("asInput", String.class);
                                value = (String) asInputStr.invoke(response, "input_field");
                            } catch (NoSuchMethodException ignored2) {
                                Method nextMethod = response.getClass().getMethod("next");
                                Object nextVal = nextMethod.invoke(response);
                                value = nextVal != null ? nextVal.toString() : "";
                            }
                        }
                        if (value == null) value = "";
                        final String finalVal = value.trim();
                        Bukkit.getScheduler().runTask(plugin, () -> {
                            try {
                                onInput.accept(finalVal);
                            } catch (Exception ex) {
                                player.sendMessage("§cGagal memproses input.");
                            }
                        });
                    }
                }
                return null;
            };

            Class<?> consumerClass = Class.forName("org.geysermc.cumulus.util.FormImage").getClassLoader()
                    .loadClass("java.util.function.Consumer");
            Object validProxy = java.lang.reflect.Proxy.newProxyInstance(
                    consumerClass.getClassLoader(),
                    new Class<?>[]{consumerClass},
                    validHandler
            );
            builder.getClass().getMethod("validResultHandler", consumerClass).invoke(builder, validProxy);

            // Set closed/cancelled handler
            java.lang.reflect.InvocationHandler cancelHandler = (proxy, method, args) -> {
                if (onCancel != null) {
                    Bukkit.getScheduler().runTask(plugin, onCancel);
                }
                return null;
            };
            Object cancelProxy = java.lang.reflect.Proxy.newProxyInstance(
                    Runnable.class.getClassLoader(),
                    new Class<?>[]{Runnable.class},
                    cancelHandler
            );
            try {
                builder.getClass().getMethod("closedOrInvalidResultHandler", Runnable.class).invoke(builder, cancelProxy);
            } catch (NoSuchMethodException ignored) {
                // Older cumulus versions might use closedResultHandler
                try {
                    builder.getClass().getMethod("closedResultHandler", Runnable.class).invoke(builder, cancelProxy);
                } catch (NoSuchMethodException ignored2) {}
            }

            // Build form and send (close any open chest GUI first so Geyser displays the modal)
            Object form = builder.getClass().getMethod("build").invoke(builder);
            Class<?> formClass = Class.forName("org.geysermc.cumulus.form.Form");
            Method sendFormMethod = apiClass.getMethod("sendForm", UUID.class, formClass);
            player.closeInventory();
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (!player.isOnline()) return;
                try {
                    sendFormMethod.invoke(api, player.getUniqueId(), form);
                } catch (Throwable ignored) {}
            }, 1L);
            return true;
        } catch (Throwable t) {
            // If reflection fails, fallback to chat input
            return false;
        }
    }

    private static String stripMiniMessage(String text) {
        if (text == null) return "";
        return text.replaceAll("<[^>]+>", "").trim();
    }

    /**
     * Opens a Bedrock native SimpleForm modal for the Vote experience.
     */
    public static boolean openVoteForm(
            Plugin plugin,
            Player player,
            String directVoteUrl,
            String webPortalUrl
    ) {
        if (!isBedrockPlayer(player)) return false;

        try {
            Class<?> apiClass = Class.forName("org.geysermc.floodgate.api.FloodgateApi");
            Object api = apiClass.getMethod("getInstance").invoke(null);

            Class<?> simpleFormClass = Class.forName("org.geysermc.cumulus.form.SimpleForm");
            Method builderMethod = simpleFormClass.getMethod("builder");
            Object builder = builderMethod.invoke(null);

            builder.getClass().getMethod("title", String.class).invoke(builder, "Apexsions Vote");

            String content = "§6§lApexsions Vote (Bedrock)\n"
                    + "§7Dukung server Apexsions dan klaim hadiah vote kamu!\n\n"
                    + "§e§lHadiah Setiap Vote:\n"
                    + " §e· §f3x Vote Keys\n"
                    + " §a· §fRp 1.000\n\n"
                    + "§b§lTautan Resmi Voting:\n"
                    + " §f· Vote Langsung: " + directVoteUrl + "\n"
                    + " §f· Portal Web: " + webPortalUrl + "\n\n"
                    + "§6§lPanduan Cepat:\n"
                    + "§71. Pilih tombol 'Vote di Minecraft-MP' di bawah untuk menyalin link di chat.\n"
                    + "§72. Masukkan username: §e" + player.getName() + " §7di halaman vote.\n"
                    + "§a3. Hadiah 3x Keys & Rp 1.000 otomatis masuk setelah vote berhasil.";

            builder.getClass().getMethod("content", String.class).invoke(builder, content);

            // Buttons
            builder.getClass().getMethod("button", String.class).invoke(builder, "Vote di Minecraft-MP");
            builder.getClass().getMethod("button", String.class).invoke(builder, "Buka Portal Web & Streak");
            builder.getClass().getMethod("button", String.class).invoke(builder, "Informasi Hadiah");
            builder.getClass().getMethod("button", String.class).invoke(builder, "Tutup");

            Class<?> responseClass = Class.forName("org.geysermc.cumulus.response.SimpleFormResponse");
            java.lang.reflect.InvocationHandler validHandler = (proxy, method, args) -> {
                if (method.getName().equals("accept") || method.getName().equals("handle")) {
                    Object response = args[0];
                    if (response != null) {
                        Method clickedM = response.getClass().getMethod("clickedButtonId");
                        int clickedId = (Integer) clickedM.invoke(response);
                        Bukkit.getScheduler().runTask(plugin, () -> {
                            if (clickedId == 0) {
                                // Direct Vote Link
                                player.sendMessage("§6Apexsions §8· §fTautan voting Minecraft-MP: §b" + directVoteUrl);
                                player.sendMessage("§7Username untuk voting: §e" + player.getName());
                                player.sendMessage("§7Hadiah: §e3x Vote Keys §f+ §aRp 1.000§7.");
                            } else if (clickedId == 1) {
                                // Portal Web Link
                                player.sendMessage("§6Apexsions §8· §fPortal Web Vote: §b" + webPortalUrl);
                                player.sendMessage("§7Cek peringkat voter, riwayat vote, dan streak harianmu.");
                            } else if (clickedId == 2) {
                                // Info message
                                player.sendMessage("§6Apexsions §8· §eHadiah Vote: §f3x Vote Keys + Rp 1.000.");
                                player.sendMessage("§7Hadiah otomatis masuk begitu kamu selesai voting.");
                            }
                        });
                    }
                }
                return null;
            };

            Class<?> consumerClass = Class.forName("org.geysermc.cumulus.util.FormImage").getClassLoader()
                    .loadClass("java.util.function.Consumer");
            Object validProxy = java.lang.reflect.Proxy.newProxyInstance(
                    consumerClass.getClassLoader(),
                    new Class<?>[]{consumerClass},
                    validHandler
            );
            builder.getClass().getMethod("validResultHandler", consumerClass).invoke(builder, validProxy);

            Object form = builder.getClass().getMethod("build").invoke(builder);
            Class<?> formClass = Class.forName("org.geysermc.cumulus.form.Form");
            Method sendFormMethod = apiClass.getMethod("sendForm", UUID.class, formClass);
            player.closeInventory();
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (!player.isOnline()) return;
                try {
                    sendFormMethod.invoke(api, player.getUniqueId(), form);
                } catch (Throwable ex) {
                    plugin.getLogger().warning("[BedrockFormAdapter] Gagal mengirim Vote SimpleForm ke "
                            + player.getName() + ": " + ex.getMessage());
                }
            }, 2L);
            return true;
        } catch (Throwable t) {
            plugin.getLogger().warning("[BedrockFormAdapter] Vote SimpleForm tidak tersedia untuk "
                    + player.getName() + ": " + t.getMessage());
            return false;
        }
    }
}
