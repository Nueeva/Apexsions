package com.apexsions.fishing.gui.dialog;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Adapter for NightCore UI Dialog API (when NightCore is present on server).
 * Returns false cleanly whenever no callback-capable dialog API is available so
 * FishingInputGUI falls back reliably to NumericAdjusterGUI / chat input.
 */
public class NativeDialogAdapter {

    private static Boolean nightcoreSupported = null;
    private static final MiniMessage MM = MiniMessage.miniMessage();

    public static Class<?> findClass(String... names) {
        ClassLoader[] loaders = new ClassLoader[]{
                NativeDialogAdapter.class.getClassLoader(),
                Thread.currentThread().getContextClassLoader(),
                Bukkit.class.getClassLoader()
        };
        for (String name : names) {
            for (ClassLoader cl : loaders) {
                if (cl == null) continue;
                try {
                    return Class.forName(name, true, cl);
                } catch (Throwable ignored) {}
            }
            try {
                return Class.forName(name);
            } catch (Throwable ignored) {}
            for (String pName : new String[]{"nightcore", "NightCore", "ApexsionsCrates"}) {
                try {
                    Plugin p = Bukkit.getPluginManager().getPlugin(pName);
                    if (p != null) {
                        return Class.forName(name, true, p.getClass().getClassLoader());
                    }
                } catch (Throwable ignored) {}
            }
        }
        return null;
    }

    public static boolean isNightCoreSupported() {
        if (nightcoreSupported == null) {
            nightcoreSupported = findClass("su.nightexpress.nightcore.ui.dialog.Dialogs") != null;
        }
        return nightcoreSupported;
    }

    public static boolean isSupported() {
        return isNightCoreSupported();
    }

    public static boolean showInput(Plugin plugin, Player player, String title, String prompt, String defaultText,
                                    Consumer<String> onInput, Runnable onCancel) {
        if (BedrockFormAdapter.isBedrockPlayer(player) || !isNightCoreSupported()) return false;
        return showNightCoreInput(plugin, player, title, prompt, defaultText, onInput, onCancel);
    }

    private static boolean showNightCoreInput(Plugin plugin, Player player, String title, String prompt, String defaultText,
                                              Consumer<String> onInput, Runnable onCancel) {
        try {
            Class<?> dialogsClass = findClass("su.nightexpress.nightcore.ui.dialog.Dialogs");
            Class<?> dialogBasesClass = findClass("su.nightexpress.nightcore.ui.dialog.build.DialogBases");
            Class<?> dialogBodiesClass = findClass("su.nightexpress.nightcore.ui.dialog.build.DialogBodies");
            Class<?> dialogInputsClass = findClass("su.nightexpress.nightcore.ui.dialog.build.DialogInputs");
            Class<?> dialogButtonsClass = findClass("su.nightexpress.nightcore.ui.dialog.build.DialogButtons");
            Class<?> dialogTypesClass = findClass("su.nightexpress.nightcore.ui.dialog.build.DialogTypes");
            Class<?> dialogActionsClass = findClass("su.nightexpress.nightcore.ui.dialog.build.DialogActions");
            Class<?> dialogResponseHandlerClass = findClass("su.nightexpress.nightcore.bridge.dialog.response.DialogResponseHandler");
            Class<?> wrappedDialogBuilderClass = findClass(
                    "su.nightexpress.nightcore.bridge.dialog.wrap.WrappedDialog$Builder",
                    "su.nightexpress.nightcore.bridge.dialog.wrap.WrappedDialog.Builder"
            );

            if (dialogsClass == null || dialogBasesClass == null || dialogBodiesClass == null || dialogInputsClass == null
                    || dialogButtonsClass == null || dialogTypesClass == null || dialogResponseHandlerClass == null || wrappedDialogBuilderClass == null) {
                return false;
            }

            String cleanTitle = (title != null && !title.isBlank()) ? title : "INPUT";
            String cleanPrompt = (prompt != null && !prompt.isBlank()) ? prompt : "Silakan masukkan teks:";
            String initialText = (defaultText != null) ? defaultText.trim() : "";

            Method baseBuilderM = null;
            try {
                baseBuilderM = dialogBasesClass.getMethod("builder", String.class);
            } catch (Throwable ignored) {
                for (Method m : dialogBasesClass.getMethods()) {
                    if (m.getName().equals("builder") && m.getParameterCount() == 1) {
                        baseBuilderM = m;
                        break;
                    }
                }
            }
            if (baseBuilderM == null) return false;
            Object baseBuilder = baseBuilderM.invoke(null, cleanTitle);

            Method plainBodyM = null;
            for (Method m : dialogBodiesClass.getMethods()) {
                if (m.getName().equals("plainMessage") && m.getParameterCount() == 1) {
                    plainBodyM = m;
                    break;
                }
            }
            if (plainBodyM != null) {
                Object plainBody = plainBodyM.invoke(null, cleanPrompt);
                for (Method m : baseBuilder.getClass().getMethods()) {
                    if (m.getName().equals("body") && m.getParameterCount() == 1) {
                        if (List.class.isAssignableFrom(m.getParameterTypes()[0])) {
                            m.invoke(baseBuilder, List.of(plainBody));
                            break;
                        } else if (m.getParameterTypes()[0].isArray()) {
                            Object arr = Array.newInstance(m.getParameterTypes()[0].getComponentType(), 1);
                            Array.set(arr, 0, plainBody);
                            m.invoke(baseBuilder, arr);
                            break;
                        }
                    }
                }
            }

            Object textBuilder = null;
            for (Method m : dialogInputsClass.getMethods()) {
                if (m.getName().equals("text") && m.getParameterCount() == 2) {
                    try {
                        textBuilder = m.invoke(null, "input_key", cleanPrompt);
                        break;
                    } catch (Throwable ignored) {}
                }
            }
            if (textBuilder == null) {
                for (Method m : dialogInputsClass.getMethods()) {
                    if (m.getName().equals("text") && m.getParameterCount() == 1) {
                        try {
                            textBuilder = m.invoke(null, "input_key");
                            break;
                        } catch (Throwable ignored) {}
                    }
                }
            }

            if (textBuilder != null) {
                if (!initialText.isEmpty()) {
                    for (Method m : textBuilder.getClass().getMethods()) {
                        if (m.getName().equals("initial") && m.getParameterCount() == 1 && m.getParameterTypes()[0] == String.class) {
                            m.invoke(textBuilder, initialText);
                            break;
                        }
                    }
                }
                for (Method m : textBuilder.getClass().getMethods()) {
                    if (m.getName().equals("labelVisible") && m.getParameterCount() == 1 && m.getParameterTypes()[0] == boolean.class) {
                        m.invoke(textBuilder, false);
                        break;
                    }
                }
                for (Method m : textBuilder.getClass().getMethods()) {
                    if (m.getName().equals("maxLength") && m.getParameterCount() == 1) {
                        m.invoke(textBuilder, 300);
                        break;
                    }
                }
                Object textInput = textBuilder.getClass().getMethod("build").invoke(textBuilder);

                for (Method m : baseBuilder.getClass().getMethods()) {
                    if (m.getName().equals("inputs") && m.getParameterCount() == 1) {
                        if (List.class.isAssignableFrom(m.getParameterTypes()[0])) {
                            m.invoke(baseBuilder, List.of(textInput));
                            break;
                        } else if (m.getParameterTypes()[0].isArray()) {
                            Object arr = Array.newInstance(m.getParameterTypes()[0].getComponentType(), 1);
                            Array.set(arr, 0, textInput);
                            m.invoke(baseBuilder, arr);
                            break;
                        }
                    }
                }
            }

            Object base = baseBuilder.getClass().getMethod("build").invoke(baseBuilder);
            Object okButton = dialogButtonsClass.getMethod("ok").invoke(null);
            Object backButton = dialogButtonsClass.getMethod("back").invoke(null);

            Object multiActionBuilder = null;
            for (Method m : dialogTypesClass.getMethods()) {
                if (m.getName().equals("multiAction") && m.getParameterCount() == 1) {
                    if (m.getParameterTypes()[0].isArray()) {
                        Object arr = Array.newInstance(m.getParameterTypes()[0].getComponentType(), 1);
                        Array.set(arr, 0, okButton);
                        multiActionBuilder = m.invoke(null, arr);
                        break;
                    } else if (List.class.isAssignableFrom(m.getParameterTypes()[0])) {
                        multiActionBuilder = m.invoke(null, List.of(okButton));
                        break;
                    }
                }
            }
            if (multiActionBuilder == null) return false;

            for (Method m : multiActionBuilder.getClass().getMethods()) {
                if (m.getName().equals("exitAction") && m.getParameterCount() == 1) {
                    m.invoke(multiActionBuilder, backButton);
                    break;
                }
            }

            Object dialogType = multiActionBuilder.getClass().getMethod("build").invoke(multiActionBuilder);
            Object dialogBuilder = wrappedDialogBuilderClass.getDeclaredConstructor().newInstance();
            for (Method m : dialogBuilder.getClass().getMethods()) {
                if (m.getName().equals("base") && m.getParameterCount() == 1) {
                    m.invoke(dialogBuilder, base);
                    break;
                }
            }
            for (Method m : dialogBuilder.getClass().getMethods()) {
                if (m.getName().equals("type") && m.getParameterCount() == 1) {
                    m.invoke(dialogBuilder, dialogType);
                    break;
                }
            }

            InvocationHandler okHandler = (proxy, method, args) -> {
                if (method.getName().equals("handle") || method.getName().equals("accept") || method.getName().equals("onResponse")) {
                    Object nbtHolder = (args != null && args.length > 2) ? args[2] : (args != null && args.length > 0 ? args[args.length - 1] : null);
                    String extracted = extractNightCoreText(nbtHolder, "input_key");
                    final String res = (extracted != null) ? extracted.trim() : "";
                    if (plugin.isEnabled()) {
                        Bukkit.getScheduler().runTask(plugin, () -> {
                            try {
                                onInput.accept(res);
                            } catch (Throwable ex) {
                                String err = ex.getMessage() != null ? ex.getMessage() : "Kesalahan tidak diketahui";
                                player.sendMessage(MM.deserialize("<red>Gagal memproses input: <err></red>", Placeholder.unparsed("err", err)));
                            }
                        });
                    }
                }
                return null;
            };

            Object okProxy = Proxy.newProxyInstance(dialogResponseHandlerClass.getClassLoader(), new Class<?>[]{dialogResponseHandlerClass}, okHandler);

            for (Method m : dialogBuilder.getClass().getMethods()) {
                if (m.getName().equals("handleResponse") && m.getParameterCount() == 2) {
                    Class<?> p0 = m.getParameterTypes()[0];
                    if (p0 == String.class) {
                        try { m.invoke(dialogBuilder, "ok", okProxy); } catch (Throwable ignored) {}
                        try { m.invoke(dialogBuilder, "confirm", okProxy); } catch (Throwable ignored) {}
                        try { m.invoke(dialogBuilder, "apply", okProxy); } catch (Throwable ignored) {}
                    } else if (dialogActionsClass != null) {
                        try {
                            Field okF = dialogActionsClass.getField("OK");
                            m.invoke(dialogBuilder, okF.get(null), okProxy);
                        } catch (Throwable ignored) {}
                    }
                }
            }

            if (onCancel != null) {
                InvocationHandler backHandler = (proxy, method, args) -> {
                    if (method.getName().equals("handle") || method.getName().equals("accept") || method.getName().equals("onResponse")) {
                        if (plugin.isEnabled()) {
                            Bukkit.getScheduler().runTask(plugin, onCancel);
                        }
                    }
                    return null;
                };
                Object backProxy = Proxy.newProxyInstance(dialogResponseHandlerClass.getClassLoader(), new Class<?>[]{dialogResponseHandlerClass}, backHandler);

                for (Method m : dialogBuilder.getClass().getMethods()) {
                    if (m.getName().equals("handleResponse") && m.getParameterCount() == 2) {
                        Class<?> p0 = m.getParameterTypes()[0];
                        if (p0 == String.class) {
                            try { m.invoke(dialogBuilder, "back", backProxy); } catch (Throwable ignored) {}
                            try { m.invoke(dialogBuilder, "cancel", backProxy); } catch (Throwable ignored) {}
                        } else if (dialogActionsClass != null) {
                            try {
                                Field backF = dialogActionsClass.getField("BACK");
                                m.invoke(dialogBuilder, backF.get(null), backProxy);
                            } catch (Throwable ignored) {}
                        }
                    }
                }
            }

            Object wrappedDialog = dialogBuilder.getClass().getMethod("build").invoke(dialogBuilder);
            for (Method m : dialogsClass.getMethods()) {
                if (m.getName().equals("showDialog") && m.getParameterCount() == 3) {
                    m.invoke(null, player, wrappedDialog, onCancel);
                    return true;
                }
            }
            for (Method m : dialogsClass.getMethods()) {
                if (m.getName().equals("showDialog") && m.getParameterCount() == 2) {
                    m.invoke(null, player, wrappedDialog);
                    return true;
                }
            }
            return false;
        } catch (Throwable t) {
            plugin.getLogger().warning("[NativeDialogAdapter] Dialog NightCore gagal, beralih ke fallback: " + t.getMessage());
            return false;
        }
    }

    private static String extractNightCoreText(Object nbtHolder, String key) {
        if (nbtHolder == null) return "";
        try {
            Method getText2 = nbtHolder.getClass().getMethod("getText", String.class, String.class);
            Object res = getText2.invoke(nbtHolder, key, "");
            if (res instanceof String s && !s.isEmpty()) return s;
        } catch (Throwable ignored) {}
        try {
            Method getText1 = nbtHolder.getClass().getMethod("getText", String.class);
            Object opt = getText1.invoke(nbtHolder, key);
            if (opt instanceof Optional<?> o && o.isPresent()) return String.valueOf(o.get());
            if (opt instanceof String s && !s.isEmpty()) return s;
        } catch (Throwable ignored) {}
        try {
            Method payloadM = nbtHolder.getClass().getMethod("payload");
            Object payload = payloadM.invoke(nbtHolder);
            if (payload instanceof com.google.gson.JsonObject json) {
                if (json.has(key)) return json.get(key).getAsString();
                if (!json.entrySet().isEmpty()) return json.entrySet().iterator().next().getValue().getAsString();
            }
        } catch (Throwable ignored) {}
        return "";
    }
}
