package com.apexsions.fishing.gui.dialog;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Universal Input GUI for ApexsionsFishing.
 * Priority:
 * 1. Bedrock Edition: Floodgate/Cumulus CustomForm (with chat fallback if unavailable/error).
 * 2. Java Edition: NightCore Native Dialog (when available).
 * 3. Reliable Fallback: NumericAdjusterGUI (for numbers, with chat option) & Chat Input (for text).
 */
public class FishingInputGUI {

    private static final MiniMessage MM = MiniMessage.miniMessage();
    private static final PlainTextComponentSerializer PLAIN = PlainTextComponentSerializer.plainText();
    private static final long CHAT_TIMEOUT_TICKS = 20L * 60L; // 60 seconds

    private record ChatSession(Consumer<String> onInput, Runnable onCancel, BukkitTask timeoutTask) {}

    private static final Map<UUID, ChatSession> activeChatSessions = new ConcurrentHashMap<>();

    public static void clearAllSessions() {
        for (ChatSession session : activeChatSessions.values()) {
            if (session.timeoutTask() != null) {
                session.timeoutTask().cancel();
            }
        }
        activeChatSessions.clear();
    }

    public static void open(Plugin plugin, Player player, String title, String prompt, String defaultText,
                            Consumer<String> onInput, Runnable onCancel) {
        if (player == null || !player.isOnline()) return;

        // 1. Bedrock Edition Form (never fall through to Java-only NativeDialog)
        if (BedrockFormAdapter.isBedrockPlayer(player)) {
            if (BedrockFormAdapter.openInputForm(plugin, player, title, prompt, defaultText, onInput, onCancel)) {
                return;
            }
            openChatInput(plugin, player, title, prompt, defaultText, onInput, onCancel);
            return;
        }

        // 2. Java Native Dialog (NightCore when available)
        if (NativeDialogAdapter.isSupported()) {
            if (NativeDialogAdapter.showInput(plugin, player, title, prompt, defaultText, onInput, onCancel)) {
                return;
            }
        }

        // 3. Reliable Chat Input Fallback (works for both Java & Bedrock)
        openChatInput(plugin, player, title, prompt, defaultText, onInput, onCancel);
    }

    public static void openNumeric(Plugin plugin, Player player, String title, String prompt, int defaultValue,
                                   int min, int max, Consumer<Integer> onNumber, Runnable onCancel) {
        if (player == null || !player.isOnline()) return;

        String formattedPrompt = prompt + " (" + min + " - " + max + ")";
        Consumer<String> numericParser = input -> {
            try {
                int val = Integer.parseInt(input.trim());
                if (val < min || val > max) {
                    player.sendMessage(MM.deserialize("<red>Nilai harus berada di antara " + min + " dan " + max + ".</red>"));
                    if (onCancel != null) onCancel.run();
                    return;
                }
                onNumber.accept(val);
            } catch (NumberFormatException e) {
                player.sendMessage(MM.deserialize("<red>Input '<val>' bukan angka bulat yang valid.</red>", Placeholder.unparsed("val", input)));
                if (onCancel != null) onCancel.run();
            }
        };

        // 1. Bedrock Edition Form (never fall through to Java-only NativeDialog)
        if (BedrockFormAdapter.isBedrockPlayer(player)) {
            if (BedrockFormAdapter.openInputForm(plugin, player, title, formattedPrompt, String.valueOf(defaultValue), numericParser, onCancel)) {
                return;
            }
            new NumericAdjusterGUI(plugin, player, title, prompt, defaultValue, min, max, onNumber, onCancel).open();
            return;
        }

        // 2. Java Native Dialog
        if (NativeDialogAdapter.isSupported()) {
            if (NativeDialogAdapter.showInput(plugin, player, title, formattedPrompt, String.valueOf(defaultValue), numericParser, onCancel)) {
                return;
            }
        }

        // 3. Native Chest GUI Adjuster (also includes a Chat Input button for exact large numbers)
        new NumericAdjusterGUI(plugin, player, title, prompt, defaultValue, min, max, onNumber, onCancel).open();
    }

    public static void openDouble(Plugin plugin, Player player, String title, String prompt, double defaultValue,
                                  double min, double max, Consumer<Double> onNumber, Runnable onCancel) {
        if (player == null || !player.isOnline()) return;

        String formattedPrompt = prompt + " (" + min + " - " + max + ")";
        Consumer<String> doubleParser = input -> {
            try {
                String sanitized = input.trim().replace(",", ".");
                double val = Double.parseDouble(sanitized);
                if (val < min || val > max) {
                    player.sendMessage(MM.deserialize("<red>Nilai harus berada di antara " + min + " dan " + max + ".</red>"));
                    if (onCancel != null) onCancel.run();
                    return;
                }
                onNumber.accept(val);
            } catch (NumberFormatException e) {
                player.sendMessage(MM.deserialize("<red>Input '<val>' bukan angka desimal yang valid.</red>", Placeholder.unparsed("val", input)));
                if (onCancel != null) onCancel.run();
            }
        };

        if (BedrockFormAdapter.isBedrockPlayer(player)) {
            if (BedrockFormAdapter.openInputForm(plugin, player, title, formattedPrompt, String.valueOf(defaultValue), doubleParser, onCancel)) {
                return;
            }
            int defaultInt = (int) Math.round(defaultValue * 100);
            int minInt = (int) Math.round(min * 100);
            int maxInt = (int) Math.round(max * 100);
            new NumericAdjusterGUI(plugin, player, title, prompt + " (Persen %)", defaultInt, minInt, maxInt,
                    val -> onNumber.accept(val / 100.0), onCancel).open();
            return;
        }

        if (NativeDialogAdapter.isSupported()) {
            if (NativeDialogAdapter.showInput(plugin, player, title, formattedPrompt, String.valueOf(defaultValue), doubleParser, onCancel)) {
                return;
            }
        }

        int defaultInt = (int) Math.round(defaultValue * 100);
        int minInt = (int) Math.round(min * 100);
        int maxInt = (int) Math.round(max * 100);
        new NumericAdjusterGUI(plugin, player, title, prompt + " (Persen %)", defaultInt, minInt, maxInt,
                val -> onNumber.accept(val / 100.0), onCancel).open();
    }

    public static void openChatInput(Plugin plugin, Player player, String title, String prompt, String defaultText,
                                     Consumer<String> onInput, Runnable onCancel) {
        if (player == null || !player.isOnline()) return;

        UUID uuid = player.getUniqueId();
        ChatSession prev = activeChatSessions.remove(uuid);
        if (prev != null && prev.timeoutTask() != null) {
            prev.timeoutTask().cancel();
        }

        player.closeInventory();
        player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.8f, 1.2f);
        player.sendMessage(MM.deserialize(
                "<#38bdf8><bold><title></bold></#38bdf8>",
                Placeholder.unparsed("title", title != null ? title : "Input")
        ));
        player.sendMessage(MM.deserialize(
                "<gray><prompt></gray>",
                Placeholder.unparsed("prompt", prompt != null ? prompt : "Ketik nilai yang diinginkan di chat:")
        ));
        if (defaultText != null && !defaultText.isBlank()) {
            player.sendMessage(MM.deserialize(
                    "<dark_gray>Nilai saat ini:</dark_gray> <yellow><def></yellow>",
                    Placeholder.unparsed("def", defaultText)
            ));
        }
        player.sendMessage(MM.deserialize("<gray>Ketik jawaban Anda di chat, atau ketik <red>batal</red> untuk membatalkan (60 detik).</gray>"));

        BukkitTask timeout = Bukkit.getScheduler().runTaskLater(plugin, () -> {
            ChatSession expired = activeChatSessions.remove(uuid);
            if (expired != null && player.isOnline()) {
                player.sendMessage(MM.deserialize("<yellow>Waktu input habis. Aksi dibatalkan.</yellow>"));
                if (expired.onCancel() != null) {
                    expired.onCancel().run();
                }
            }
        }, CHAT_TIMEOUT_TICKS);

        activeChatSessions.put(uuid, new ChatSession(onInput, onCancel, timeout));
    }

    public static class ChatInputListener implements Listener {
        private final Plugin plugin;

        public ChatInputListener(Plugin plugin) {
            this.plugin = plugin;
        }

        @EventHandler(priority = EventPriority.LOWEST)
        public void onAsyncChat(AsyncChatEvent event) {
            Player player = event.getPlayer();
            ChatSession session = activeChatSessions.remove(player.getUniqueId());
            if (session == null) return;

            event.setCancelled(true);
            if (session.timeoutTask() != null) {
                session.timeoutTask().cancel();
            }

            String raw = PLAIN.serialize(event.message()).trim();
            if (raw.equalsIgnoreCase("batal") || raw.equalsIgnoreCase("cancel")) {
                if (plugin.isEnabled()) {
                    Bukkit.getScheduler().runTask(plugin, () -> {
                        player.sendMessage(MM.deserialize("<yellow>Input dibatalkan.</yellow>"));
                        if (session.onCancel() != null) {
                            session.onCancel().run();
                        }
                    });
                }
                return;
            }

            if (plugin.isEnabled()) {
                Bukkit.getScheduler().runTask(plugin, () -> {
                    try {
                        session.onInput().accept(raw);
                    } catch (Throwable t) {
                        String err = t.getMessage() != null ? t.getMessage() : "Kesalahan tidak diketahui";
                        player.sendMessage(MM.deserialize("<red>Gagal memproses input: <err></red>", Placeholder.unparsed("err", err)));
                        if (session.onCancel() != null) {
                            session.onCancel().run();
                        }
                    }
                });
            }
        }

        @EventHandler
        public void onQuit(PlayerQuitEvent event) {
            ChatSession session = activeChatSessions.remove(event.getPlayer().getUniqueId());
            if (session != null && session.timeoutTask() != null) {
                session.timeoutTask().cancel();
            }
        }
    }
}
