package com.apexsions.chat.emoji;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Registry and injection-safe tokenizer for the 16 Apexsions V5.5 pixel-art chat emojis
 * (`apexsions:ui_hud` & `minecraft:default`, U+E440..U+E44F).
 *
 * Strictly preserves literal user text as plain Component.text(...) (never MiniMessage-parsed)
 * so untrusted player input cannot inject formatting tags.
 */
public final class ChatEmojiRegistry {

    public static final Key FONT_UI_HUD = Key.key("apexsions", "ui_hud");
    private static final MiniMessage MM = MiniMessage.miniMessage();

    public record EmojiEntry(
            @NotNull String key,
            @NotNull String code,
            @NotNull String glyph,
            @NotNull String fallbackMiniMessage,
            @NotNull String label,
            @NotNull Material displayIcon
    ) {}

    private static final Map<String, EmojiEntry> BY_KEY;
    private static final List<EmojiEntry> ORDERED;
    private static final Pattern EMOJI_PATTERN;

    static {
        Map<String, EmojiEntry> map = new LinkedHashMap<>();
        register(map, "gg", "\uE440", "<gold>[GG]</gold>", "Good Game", Material.GOLD_INGOT);
        register(map, "fire", "\uE441", "<#ff6b35>[FIRE]</#ff6b35>", "Membara / Gacor", Material.BLAZE_POWDER);
        register(map, "crown", "\uE442", "<#f5c542>[CROWN]</#f5c542>", "Mahkota Raja", Material.GOLDEN_HELMET);
        register(map, "star", "\uE443", "<yellow>★</yellow>", "Bintang", Material.NETHER_STAR);
        register(map, "heart", "\uE444", "<red>♥</red>", "Hati", Material.POPPY);
        register(map, "skull", "\uE445", "<gray>[SKULL]</gray>", "Tengkorak", Material.SKELETON_SKULL);
        register(map, "sword", "\uE446", "<aqua>[SWORD]</aqua>", "Pedang RPG", Material.DIAMOND_SWORD);
        register(map, "fish", "\uE447", "<#38bdf8>[FISH]</#38bdf8>", "Ikan 3D", Material.TROPICAL_FISH);
        register(map, "coin", "\uE448", "<gold>[COIN]</gold>", "Koin Rupiah", Material.SUNFLOWER);
        register(map, "diamond", "\uE449", "<aqua>♦</aqua>", "Permata Diamond", Material.DIAMOND);
        register(map, "check", "\uE44A", "<green>✓</green>", "Centang / Setuju", Material.LIME_DYE);
        register(map, "cross", "\uE44B", "<red>✕</red>", "Silang / Tolak", Material.RED_DYE);
        register(map, "laugh", "\uE44C", "<yellow>XD</yellow>", "Ngakak", Material.HONEY_BOTTLE);
        register(map, "cry", "\uE44D", "<aqua>T_T</aqua>", "Sedih / Nangis", Material.GHAST_TEAR);
        register(map, "wave", "\uE44E", "<#fde047>[WAVE]</#fde047>", "Sapa / Halo", Material.FEATHER);
        register(map, "apex", "\uE44F", "<#c084fc>✦</#c084fc>", "Lambang Apexsions", Material.AMETHYST_SHARD);

        BY_KEY = Collections.unmodifiableMap(map);
        ORDERED = List.copyOf(map.values());
        EMOJI_PATTERN = Pattern.compile(":(" + String.join("|", map.keySet()) + "):", Pattern.CASE_INSENSITIVE);
    }

    private ChatEmojiRegistry() {}

    private static void register(
            Map<String, EmojiEntry> map,
            String key,
            String glyph,
            String fallback,
            String label,
            Material icon
    ) {
        map.put(key, new EmojiEntry(key, ":" + key + ":", glyph, fallback, label, icon));
    }

    public static @NotNull List<EmojiEntry> getAll() {
        return ORDERED;
    }

    public static @Nullable EmojiEntry getByKey(@Nullable String key) {
        if (key == null) return null;
        return BY_KEY.get(key.toLowerCase(Locale.ROOT).trim());
    }

    public static boolean containsEmojiCode(@Nullable String text) {
        return text != null && EMOJI_PATTERN.matcher(text).find();
    }

    /**
     * Parses a plain text token, replacing recognized :shortcode: occurrences with either pixel-art
     * glyphs (Java RP + emoji enabled) or crisp Bedrock-safe MiniMessage fallback tags.
     * All literal text outside shortcodes remains strictly unparsed Component.text(...).
     */
    public static @NotNull Component renderTextWithEmojis(@Nullable String text, boolean usePixelGlyphs) {
        if (text == null || text.isEmpty()) {
            return Component.empty();
        }
        Matcher matcher = EMOJI_PATTERN.matcher(text);
        if (!matcher.find()) {
            return Component.text(text);
        }

        Component result = Component.empty();
        int lastEnd = 0;
        matcher.reset();
        while (matcher.find()) {
            if (matcher.start() > lastEnd) {
                result = result.append(Component.text(text.substring(lastEnd, matcher.start())));
            }
            String key = matcher.group(1).toLowerCase(Locale.ROOT);
            EmojiEntry entry = BY_KEY.get(key);
            if (entry != null) {
                result = result.append(renderSingleEmoji(entry, usePixelGlyphs));
            } else {
                result = result.append(Component.text(matcher.group(0)));
            }
            lastEnd = matcher.end();
        }
        if (lastEnd < text.length()) {
            result = result.append(Component.text(text.substring(lastEnd)));
        }
        return result;
    }

    public static @NotNull Component renderSingleEmoji(@NotNull EmojiEntry entry, boolean usePixelGlyph) {
        Component hover = MM.deserialize("<gold>" + entry.code() + "</gold> <dark_gray>·</dark_gray> <gray>" + entry.label() + "</gray>");
        if (usePixelGlyph) {
            return Component.text(entry.glyph())
                    .color(NamedTextColor.WHITE)
                    .font(FONT_UI_HUD)
                    .hoverEvent(HoverEvent.showText(hover));
        }
        return MM.deserialize(entry.fallbackMiniMessage()).hoverEvent(HoverEvent.showText(hover));
    }
}
