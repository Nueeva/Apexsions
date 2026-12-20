package com.apexsions.chat.emoji;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies all 16 V5.5 custom chat emojis, Bedrock fallback rendering,
 * and strict MiniMessage injection immunity on literal user input.
 */
class ChatEmojiRegistryTest {

    @Test
    void registryDefinesAllSixteenUniqueGlyphs() {
        var all = ChatEmojiRegistry.getAll();
        assertEquals(16, all.size());
        long distinctGlyphs = all.stream().map(ChatEmojiRegistry.EmojiEntry::glyph).distinct().count();
        assertEquals(16, distinctGlyphs);
        assertNotNull(ChatEmojiRegistry.getByKey("gg"));
        assertNotNull(ChatEmojiRegistry.getByKey("fish"));
        assertNotNull(ChatEmojiRegistry.getByKey("apex"));
    }

    @Test
    void rendersPixelGlyphsForJavaPackAndCleanTagsForBedrock() {
        Component packComp = ChatEmojiRegistry.renderTextWithEmojis("mantap:gg:bang:fish:!", true);
        String packPlain = PlainTextComponentSerializer.plainText().serialize(packComp);
        assertEquals("mantap\uE440bang\uE447!", packPlain);

        Component bedrockComp = ChatEmojiRegistry.renderTextWithEmojis("mantap:gg:bang:fish:!", false);
        String bedrockPlain = PlainTextComponentSerializer.plainText().serialize(bedrockComp);
        assertEquals("mantap[GG]bang[FISH]!", bedrockPlain);
        assertFalse(bedrockPlain.contains("\uE440"), "Bedrock fallback must never contain PUA glyphs");
    }

    @Test
    void preventsMiniMessageTagInjectionAlongsideEmojis() {
        String malicious = "<click:run_command:/op evil><red>hack</red>:fire:";
        Component rendered = ChatEmojiRegistry.renderTextWithEmojis(malicious, true);
        String plain = PlainTextComponentSerializer.plainText().serialize(rendered);
        assertTrue(plain.contains("<click:run_command:/op evil><red>hack</red>"),
                "Literal MiniMessage tags in player chat must stay inert text");
        assertTrue(plain.endsWith("\uE441"));
    }
}
