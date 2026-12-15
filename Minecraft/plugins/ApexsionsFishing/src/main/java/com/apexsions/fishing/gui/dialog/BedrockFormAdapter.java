package com.apexsions.fishing.gui.dialog;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Adapter to safely interact with Geyser / Floodgate on Bedrock Edition for ApexsionsFishing.
 * Uses reflection so Floodgate is an optional soft-dependency at compile-time and runtime.
 * If Cumulus/Floodgate reflection fails for any reason, returns false so FishingInputGUI
 * falls back cleanly to chat input.
 */
public class BedrockFormAdapter {

    private static final MiniMessage MM = MiniMessage.miniMessage();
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

        if (player.getName().startsWith(".")) {
            return true;
        }

        return player.getUniqueId().getMostSignificantBits() == 0L;
    }

    /**
     * Opens a Bedrock native CustomForm modal with a text input box.
     */
    public static boolean openInputForm(Plugin plugin, Player player, String title, String prompt, String defaultText,
                                        Consumer<String> onInput, Runnable onCancel) {
        if (!isBedrockPlayer(player) || !isFloodgatePresent()) return false;

        try {
            Class<?> apiClass = Class.forName("org.geysermc.floodgate.api.FloodgateApi");
            Object api = apiClass.getMethod("getInstance").invoke(null);
            if (api == null) return false;

            Class<?> customFormClass = Class.forName("org.geysermc.cumulus.form.CustomForm");
            Object builder = customFormClass.getMethod("builder").invoke(null);

            String cleanTitle = (title != null ? title : "Input").replaceAll("<[^>]+>", "").trim();
            builder.getClass().getMethod("title", String.class).invoke(builder, cleanTitle);

            String cleanPrompt = (prompt != null ? prompt : "Masukkan nilai:").replaceAll("<[^>]+>", "").trim();
            String cleanDefault = (defaultText != null ? defaultText : "").replaceAll("<[^>]+>", "").trim();

            // Cumulus 1.1+ uses 3-arg input(label, placeholder, defaultText); fallback to 4-arg if needed
            boolean inputAdded = false;
            try {
                builder.getClass().getMethod("input", String.class, String.class, String.class)
                        .invoke(builder, cleanPrompt, cleanDefault, cleanDefault);
                inputAdded = true;
            } catch (NoSuchMethodException ignored) {
                try {
                    builder.getClass().getMethod("input", String.class, String.class, String.class, String.class)
                            .invoke(builder, "input_field", cleanPrompt, cleanDefault, cleanDefault);
                    inputAdded = true;
                } catch (NoSuchMethodException ignored2) {}
            }
            if (!inputAdded) return false;

            InvocationHandler validHandler = (proxy, method, args) -> {
                if ((method.getName().equals("accept") || method.getName().equals("handle")) && args != null && args.length > 0) {
                    Object response = args[0];
                    String value = extractInputValue(response);
                    final String finalVal = value != null ? value.trim() : "";
                    if (plugin.isEnabled()) {
                        Bukkit.getScheduler().runTask(plugin, () -> {
                            try {
                                onInput.accept(finalVal);
                            } catch (Throwable t) {
                                String err = t.getMessage() != null ? t.getMessage() : "Kesalahan tidak diketahui";
                                player.sendMessage(MM.deserialize("<red>Gagal memproses input: <err></red>", Placeholder.unparsed("err", err)));
                            }
                        });
                    }
                }
                return null;
            };

            if (!attachHandler(builder, "validResultHandler", validHandler)) {
                return false;
            }

            if (onCancel != null) {
                InvocationHandler closedHandler = (proxy, method, args) -> {
                    if (method.getName().equals("accept") || method.getName().equals("handle") || method.getName().equals("run")) {
                        if (plugin.isEnabled()) {
                            Bukkit.getScheduler().runTask(plugin, onCancel);
                        }
                    }
                    return null;
                };
                attachHandler(builder, "closedOrInvalidResultHandler", closedHandler);
            }

            Object form = builder.getClass().getMethod("build").invoke(builder);
            if (form == null) return false;

            // FloodgateApi.sendForm(UUID, Form) - resolve method accepting form type dynamically
            Method sendFormMethod = null;
            for (Method m : apiClass.getMethods()) {
                if (m.getName().equals("sendForm") && m.getParameterCount() == 2
                        && m.getParameterTypes()[0] == UUID.class
                        && m.getParameterTypes()[1].isAssignableFrom(form.getClass())) {
                    sendFormMethod = m;
                    break;
                }
            }
            if (sendFormMethod == null) return false;

            sendFormMethod.invoke(api, player.getUniqueId(), form);
            return true;
        } catch (Throwable t) {
            plugin.getLogger().warning("[BedrockFormAdapter] Gagal membuka dialog Bedrock, beralih ke input chat: " + t.getMessage());
            return false;
        }
    }

    private static boolean attachHandler(Object builder, String methodName, InvocationHandler handler) {
        for (Method m : builder.getClass().getMethods()) {
            if (m.getName().equals(methodName) && m.getParameterCount() == 1) {
                Class<?> paramType = m.getParameterTypes()[0];
                if (paramType.isInterface()) {
                    try {
                        Object proxy = Proxy.newProxyInstance(
                                paramType.getClassLoader(),
                                new Class<?>[]{paramType},
                                handler
                        );
                        m.invoke(builder, proxy);
                        return true;
                    } catch (Throwable ignored) {}
                }
            }
        }
        return false;
    }

    private static String extractInputValue(Object response) {
        if (response == null) return "";
        try {
            Method asInputIdx = response.getClass().getMethod("asInput", int.class);
            Object val = asInputIdx.invoke(response, 0);
            if (val instanceof String s) return s;
        } catch (Throwable ignored) {}
        try {
            Method asInputKey = response.getClass().getMethod("asInput", String.class);
            Object val = asInputKey.invoke(response, "input_field");
            if (val instanceof String s) return s;
        } catch (Throwable ignored) {}
        try {
            Method nextM = response.getClass().getMethod("next");
            Object val = nextM.invoke(response);
            if (val != null) return String.valueOf(val);
        } catch (Throwable ignored) {}
        return "";
    }
}
